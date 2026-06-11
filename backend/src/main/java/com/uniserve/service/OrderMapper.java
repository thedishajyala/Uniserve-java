package com.uniserve.service;

import com.uniserve.model.Order;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class OrderMapper {

    private final UserMapper userMapper;

    public OrderMapper(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public Map<String, Object> toMap(Order order) {
        return toMap(order, null, null, null);
    }

    public Map<String, Object> toMap(Order order, String userFields, String partnerFields, String requestedFields) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("_id", order.getId());
        map.put("pickup_type", order.getPickupType());
        map.put("pickup_location", order.getPickupLocation());
        map.put("delivery_hostel", order.getDeliveryHostel());
        map.put("delivery_room", order.getDeliveryRoom());
        map.put("is_prepaid", order.isPrepaid());
        map.put("item_details", order.getItemDetails());
        map.put("special_instructions", order.getSpecialInstructions());
        map.put("price", order.getPrice());
        map.put("commission", order.getCommission());
        map.put("delivery_earning", order.getDeliveryEarning());
        map.put("status", order.getStatus());
        map.put("payment_method", order.getPaymentMethod());
        map.put("payment_status", order.getPaymentStatus());
        map.put("razorpay_order_id", order.getRazorpayOrderId());
        map.put("razorpay_payment_id", order.getRazorpayPaymentId());
        map.put("accepted_at", order.getAcceptedAt());
        map.put("picked_at", order.getPickedAt());
        map.put("delivered_at", order.getDeliveredAt());
        map.put("response_time", order.getResponseTime());
        map.put("createdAt", order.getCreatedAt());
        map.put("updatedAt", order.getUpdatedAt());

        if (userFields != null) {
            map.put("user_id", userMapper.populateUser(userMapper.extractId(order.getUserId()), userFields.split(" ")));
        } else {
            map.put("user_id", order.getUserId());
        }

        if (partnerFields != null) {
            map.put("delivery_partner_id", userMapper.populateUser(userMapper.extractId(order.getDeliveryPartnerId()), partnerFields.split(" ")));
        } else {
            map.put("delivery_partner_id", order.getDeliveryPartnerId());
        }

        if (requestedFields != null) {
            map.put("requested_partner_ids", userMapper.populateUsers(order.getRequestedPartnerIds(), requestedFields.split(" ")));
        } else {
            map.put("requested_partner_ids", order.getRequestedPartnerIds());
        }

        return map;
    }

    public Map<String, Object> toMapWithUser(Order order) {
        return toMap(order,
                "name email hostel room_no enrollment_no phone total_deliveries total_reviews rating",
                null, null);
    }

    public Map<String, Object> toMapFull(Order order) {
        return toMap(order,
                "name email hostel room_no enrollment_no phone total_deliveries total_reviews rating",
                "name email hostel room_no rating enrollment_no phone total_deliveries total_reviews",
                "name hostel room_no enrollment_no phone rating total_deliveries total_reviews");
    }

    public List<Map<String, Object>> toMapList(List<Order> orders, String userFields, String partnerFields) {
        return orders.stream()
                .map(o -> toMap(o, userFields, partnerFields, null))
                .toList();
    }
}
