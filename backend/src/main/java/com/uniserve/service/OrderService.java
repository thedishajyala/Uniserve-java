package com.uniserve.service;

import com.uniserve.config.UniServeProperties;
import com.uniserve.exception.ApiException;
import com.uniserve.model.Order;
import com.uniserve.model.User;
import com.uniserve.repository.OrderRepository;
import com.uniserve.repository.UserRepository;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.json.JSONObject;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PricingEngine pricingEngine;
    private final MatchingEngine matchingEngine;
    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final UniServeProperties properties;
    private final SocketEventService socketEventService;

    public OrderService(OrderRepository orderRepository, UserRepository userRepository,
                        PricingEngine pricingEngine, MatchingEngine matchingEngine,
                        OrderMapper orderMapper, UserMapper userMapper,
                        UniServeProperties properties, SocketEventService socketEventService) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.pricingEngine = pricingEngine;
        this.matchingEngine = matchingEngine;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.properties = properties;
        this.socketEventService = socketEventService;
    }

    public Map<String, Object> createPayment(String pickupType, String pickupLocation) {
        try {
            Map<String, Double> pricing = pricingEngine.calculatePricing(pickupType, pickupLocation);
            int amount = (int) (pricing.get("price") * 100);

            RazorpayClient razorpay = new RazorpayClient(properties.getRazorpayKeyId(), properties.getRazorpayKeySecret());
            JSONObject options = new JSONObject();
            options.put("amount", amount);
            options.put("currency", "INR");
            options.put("receipt", "receipt_order_" + System.currentTimeMillis());

            com.razorpay.Order razorpayOrder = razorpay.orders.create(options);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("id", razorpayOrder.get("id"));
            response.put("amount", razorpayOrder.get("amount"));
            response.put("currency", razorpayOrder.get("currency"));
            return response;
        } catch (RazorpayException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Error creating Razorpay order");
        }
    }

    public Map<String, Object> createOrder(User user, Map<String, Object> body) {
        String pickupType = (String) body.get("pickup_type");
        String pickupLocation = (String) body.get("pickup_location");
        String deliveryHostel = (String) body.get("delivery_hostel");
        String deliveryRoom = (String) body.get("delivery_room");
        String itemDetails = (String) body.get("item_details");
        String specialInstructions = body.get("special_instructions") != null ? (String) body.get("special_instructions") : "";
        boolean isPrepaid = Boolean.TRUE.equals(body.get("is_prepaid"));
        String razorpayOrderId = (String) body.get("razorpay_order_id");
        String razorpayPaymentId = (String) body.get("razorpay_payment_id");
        String razorpaySignature = (String) body.get("razorpay_signature");

        if (pickupType == null || pickupLocation == null || deliveryHostel == null
                || deliveryRoom == null || itemDetails == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "All fields are required");
        }

        if (isPrepaid) {
            verifyRazorpaySignature(razorpayOrderId, razorpayPaymentId, razorpaySignature);
        }

        Map<String, Object> gateValidation = pricingEngine.validateGate3IsParcel(pickupLocation, itemDetails);
        Map<String, Double> pricing = pricingEngine.calculatePricing(pickupType, pickupLocation);

        Order order = new Order();
        order.setUserId(user.getId());
        order.setPickupType(pickupType);
        order.setPickupLocation(pickupLocation);
        order.setDeliveryHostel(deliveryHostel);
        order.setDeliveryRoom(deliveryRoom);
        order.setItemDetails(itemDetails);
        order.setPrepaid(isPrepaid);
        order.setSpecialInstructions(specialInstructions);
        order.setPrice(pricing.get("price"));
        order.setCommission(pricing.get("commission"));
        order.setDeliveryEarning(pricing.get("delivery_earning"));
        order.setPaymentStatus(isPrepaid ? "paid" : "pending");
        order.setRazorpayOrderId(razorpayOrderId);
        order.setRazorpayPaymentId(razorpayPaymentId);
        order.setStatus("pending");

        order = orderRepository.save(order);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("order", orderMapper.toMap(order,
                "name email hostel room_no enrollment_no phone total_deliveries total_reviews rating",
                null, null));
        response.put("parcelOnly", gateValidation.get("parcelOnly"));
        return response;
    }

    public Map<String, Object> getPartners(User user, String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        List<User> partners = userRepository.findByAvailableTrueAndProfileCompleteTrueAndIdNot(user.getId());
        List<Map<String, Object>> ranked = matchingEngine.rankPartners(partners, order.getDeliveryHostel());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("partners", ranked);
        response.put("count", ranked.size());
        return response;
    }

    public Map<String, Object> requestPartner(User user, Map<String, String> body) {
        String orderId = body.get("order_id");
        String partnerId = body.get("partner_id");

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        if (!userMapper.extractId(order.getUserId()).equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized");
        }
        if (order.getDeliveryPartnerId() != null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Order already has a partner");
        }

        User partner = userRepository.findById(partnerId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Partner not available"));
        if (!partner.isAvailable()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Partner not available");
        }

        List<Object> requested = order.getRequestedPartnerIds();
        if (requested == null) requested = new ArrayList<>();
        if (!requested.contains(partnerId)) {
            requested.add(partnerId);
        }
        order.setRequestedPartnerIds(requested);
        order.setStatus("requested");
        order = orderRepository.save(order);

        Map<String, Object> orderPayload = new LinkedHashMap<>();
        orderPayload.put("_id", order.getId());
        orderPayload.put("pickup_location", order.getPickupLocation());
        orderPayload.put("delivery_hostel", order.getDeliveryHostel());
        orderPayload.put("delivery_room", order.getDeliveryRoom());
        orderPayload.put("item_details", order.getItemDetails());
        orderPayload.put("price", order.getPrice());
        orderPayload.put("delivery_earning", order.getDeliveryEarning());

        Map<String, Object> requester = new LinkedHashMap<>();
        requester.put("name", user.getName());
        requester.put("hostel", user.getHostel());
        requester.put("room_no", user.getRoomNo());
        requester.put("enrollment_no", user.getEnrollmentNo());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("order", orderPayload);
        payload.put("requester", requester);
        socketEventService.emitToUser(partnerId, "incoming_order_request", payload);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("order", orderMapper.toMapWithUser(order));
        response.put("message", "Request sent to partner");
        return response;
    }

    public Map<String, Object> respondToOrder(User user, Map<String, String> body) {
        String orderId = body.get("order_id");
        String response = body.get("response");

        if (!List.of("accepted", "declined").contains(response)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Response must be accepted or declined");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        boolean wasRequested = order.getRequestedPartnerIds().stream()
                .anyMatch(id -> userMapper.extractId(id).equals(user.getId()));
        if (!wasRequested) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This request was not sent to you");
        }
        if (!"requested".equals(order.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Order is no longer available");
        }

        String requesterId = userMapper.extractId(order.getUserId());

        if ("accepted".equals(response)) {
            List<Object> otherRequested = new ArrayList<>(order.getRequestedPartnerIds());
            order.setDeliveryPartnerId(user.getId());
            order.setStatus("accepted");
            order.setAcceptedAt(Instant.now());
            order.setRequestedPartnerIds(new ArrayList<>());
            order = orderRepository.save(order);

            Map<String, Object> partnerInfo = new LinkedHashMap<>();
            partnerInfo.put("_id", user.getId());
            partnerInfo.put("name", user.getName());
            partnerInfo.put("hostel", user.getHostel());
            partnerInfo.put("room_no", user.getRoomNo());
            partnerInfo.put("enrollment_no", user.getEnrollmentNo());
            partnerInfo.put("rating", user.getRating());

            Map<String, Object> acceptPayload = new LinkedHashMap<>();
            acceptPayload.put("order_id", orderId);
            acceptPayload.put("response", "accepted");
            acceptPayload.put("partner", partnerInfo);
            socketEventService.emitToUser(requesterId, "order_request_response", acceptPayload);

            for (Object pid : otherRequested) {
                String partnerIdStr = userMapper.extractId(pid);
                if (!partnerIdStr.equals(user.getId())) {
                    socketEventService.emitToUser(partnerIdStr, "order_taken", Map.of("order_id", orderId));
                }
            }

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("order", orderMapper.toMap(order,
                    "name hostel room_no enrollment_no",
                    "name hostel room_no enrollment_no rating total_deliveries total_reviews",
                    null));
            result.put("message", "Order accepted! Chat is now open.");
            return result;
        } else {
            order.setRequestedPartnerIds(
                    order.getRequestedPartnerIds().stream()
                            .filter(id -> !userMapper.extractId(id).equals(user.getId()))
                            .collect(ArrayList::new, ArrayList::add, ArrayList::addAll)
            );
            if (order.getRequestedPartnerIds().isEmpty()) {
                order.setStatus("pending");
            }
            order = orderRepository.save(order);

            Map<String, Object> declinePayload = new LinkedHashMap<>();
            declinePayload.put("order_id", orderId);
            declinePayload.put("response", "declined");
            declinePayload.put("partnerName", user.getName());
            socketEventService.emitToUser(requesterId, "order_request_response", declinePayload);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("order", orderMapper.toMapWithUser(order));
            result.put("message", "Order declined");
            return result;
        }
    }

    public List<Map<String, Object>> getIncomingRequests(User user) {
        return orderRepository.findByRequestedPartnerIdsContainingAndStatus(user.getId(), "requested").stream()
                .map(o -> orderMapper.toMap(o, "name hostel room_no enrollment_no phone", null, null))
                .toList();
    }

    public Map<String, Object> updateStatus(User user, Map<String, String> body) {
        String orderId = body.get("order_id");
        String status = body.get("status");

        List<String> validStatuses = List.of("picked", "on_the_way", "delivered", "cancelled");
        if (!validStatuses.contains(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        String partnerId = userMapper.extractId(order.getDeliveryPartnerId());
        String ownerId = userMapper.extractId(order.getUserId());
        boolean isPartner = partnerId != null && partnerId.equals(user.getId());
        boolean isOwner = ownerId.equals(user.getId());

        if (!isPartner && !isOwner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized to update this order");
        }

        order.setStatus(status);
        if ("picked".equals(status)) order.setPickedAt(Instant.now());
        if ("delivered".equals(status)) {
            order.setDeliveredAt(Instant.now());
            if (partnerId != null) {
                final double deliveryEarning = order.getDeliveryEarning();
                final Instant acceptedAt = order.getAcceptedAt();
                final Instant createdAt = order.getCreatedAt();
                userRepository.findById(partnerId).ifPresent(partner -> {
                    partner.setTotalDeliveries(partner.getTotalDeliveries() + 1);
                    partner.setSuccessfulDeliveries(partner.getSuccessfulDeliveries() + 1);
                    partner.setTotalEarnings(partner.getTotalEarnings() + deliveryEarning);
                    if (acceptedAt != null && createdAt != null) {
                        double responseMin = Duration.between(createdAt, acceptedAt).toMinutes();
                        int total = partner.getTotalDeliveries();
                        partner.setAvgResponseTime(
                                (partner.getAvgResponseTime() * (total - 1) + responseMin) / total
                        );
                    }
                    userRepository.save(partner);
                });
            }
        }

        order = orderRepository.save(order);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", orderMapper.toMap(order,
                "name email hostel room_no enrollment_no rating phone total_deliveries total_reviews",
                "name email hostel room_no rating enrollment_no phone total_deliveries total_reviews",
                null));
        result.put("message", "Order status updated to " + status);
        return result;
    }

    public Map<String, Object> settlePayment(Map<String, String> body) {
        String orderId = body.get("order_id");
        String razorpayOrderId = body.get("razorpay_order_id");
        String razorpayPaymentId = body.get("razorpay_payment_id");
        String razorpaySignature = body.get("razorpay_signature");

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        verifyRazorpaySignature(razorpayOrderId, razorpayPaymentId, razorpaySignature);

        order.setPaymentMethod("online");
        order.setPaymentStatus("paid");
        order.setRazorpayOrderId(razorpayOrderId);
        order.setRazorpayPaymentId(razorpayPaymentId);
        order = orderRepository.save(order);

        socketEventService.emitToOrder(orderId, "payment_settled",
                Map.of("order_id", orderId, "payment_method", "online"));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", orderMapper.toMap(order, null, null, null));
        result.put("message", "Payment settled successfully!");
        return result;
    }

    public Map<String, Object> cancelOrder(User user, Map<String, String> body) {
        String orderId = body.get("order_id");
        String reason = body.get("reason");

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        String ownerId = userMapper.extractId(order.getUserId());
        String partnerId = userMapper.extractId(order.getDeliveryPartnerId());
        boolean isOwner = ownerId.equals(user.getId());
        boolean isPartner = partnerId != null && partnerId.equals(user.getId());

        if (!isOwner && !isPartner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized");
        }

        List<String> cancellable = List.of("pending", "requested", "accepted");
        if (!cancellable.contains(order.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Cannot cancel an order that is already \"" + order.getStatus() + "\"");
        }

        order.setStatus("cancelled");
        order.setRequestedPartnerIds(new ArrayList<>());
        order = orderRepository.save(order);

        String notifyUserId = isOwner ? partnerId : ownerId;
        if (notifyUserId != null) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("order_id", orderId);
            payload.put("cancelled_by", user.getName());
            payload.put("reason", reason != null ? reason : "No reason given");
            socketEventService.emitToUser(notifyUserId, "order_cancelled", payload);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "Order cancelled successfully");
        result.put("order", orderMapper.toMap(order, "name", "name", null));
        return result;
    }

    public List<Map<String, Object>> getMyOrders(User user) {
        return orderMapper.toMapList(
                orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId()),
                "name email hostel room_no rating enrollment_no phone total_deliveries total_reviews",
                "name email hostel room_no rating enrollment_no phone total_deliveries total_reviews"
        );
    }

    public List<Map<String, Object>> getMyDeliveries(User user) {
        return orderMapper.toMapList(
                orderRepository.findByDeliveryPartnerIdOrderByCreatedAtDesc(user.getId()),
                "name email hostel room_no enrollment_no phone total_deliveries total_reviews rating",
                null
        );
    }

    public Map<String, Object> getOrderById(User user, String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        String ownerId = userMapper.extractId(order.getUserId());
        String partnerId = userMapper.extractId(order.getDeliveryPartnerId());
        boolean isInvolved = ownerId.equals(user.getId())
                || (partnerId != null && partnerId.equals(user.getId()))
                || order.getRequestedPartnerIds().stream()
                .anyMatch(id -> userMapper.extractId(id).equals(user.getId()));

        if (!isInvolved) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not authorized");
        }

        return orderMapper.toMapFull(order);
    }

    private void verifyRazorpaySignature(String orderId, String paymentId, String signature) {
        try {
            String body = orderId + "|" + paymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.getRazorpayKeySecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            if (!hex.toString().equals(signature)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Payment verification failed");
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment verification failed");
        }
    }
}
