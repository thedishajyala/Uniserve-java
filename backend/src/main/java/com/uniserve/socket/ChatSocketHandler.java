package com.uniserve.socket;

import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIOServer;
import com.uniserve.model.Message;
import com.uniserve.repository.MessageRepository;
import com.uniserve.repository.OrderRepository;
import com.uniserve.service.SocketEventService;
import com.uniserve.service.UserMapper;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class ChatSocketHandler {

    private final MessageRepository messageRepository;
    private final OrderRepository orderRepository;
    private final SocketEventService socketEventService;
    private final UserMapper userMapper;

    public ChatSocketHandler(MessageRepository messageRepository, OrderRepository orderRepository,
                             SocketEventService socketEventService, UserMapper userMapper) {
        this.messageRepository = messageRepository;
        this.orderRepository = orderRepository;
        this.socketEventService = socketEventService;
        this.userMapper = userMapper;
    }

    public void registerListeners(SocketIOServer server) {
        server.addConnectListener(client -> System.out.println("Socket connected: " + client.getSessionId()));

        server.addEventListener("join_user_room", Map.class, (client, data, ack) -> {
            String userId = (String) data.get("userId");
            client.joinRoom("user_" + userId);
            System.out.println("User " + userId + " joined personal room");
        });

        server.addEventListener("join_order_room", Map.class, (client, data, ack) -> {
            String orderId = (String) data.get("orderId");
            client.joinRoom("order_" + orderId);
            System.out.println("User " + data.get("userId") + " joined room order_" + orderId);
        });

        server.addEventListener("send_message", Map.class, (client, data, ack) -> {
            try {
                String orderId = (String) data.get("orderId");
                String senderId = (String) data.get("senderId");
                String content = data.get("content") != null ? (String) data.get("content") : "";
                String type = data.get("type") != null ? (String) data.get("type") : "text";
                String imageUrl = data.get("image_url") != null ? (String) data.get("image_url") : null;

                Map<String, Object> savedMessage;
                if ("image".equals(type) && imageUrl != null) {
                    savedMessage = new LinkedHashMap<>();
                    savedMessage.put("orderId", orderId);
                    savedMessage.put("sender_id", senderId);
                    savedMessage.put("type", "image");
                    savedMessage.put("image_url", imageUrl);
                    savedMessage.put("content", "");
                    savedMessage.put("createdAt", Instant.now().toString());
                } else {
                    Message message = new Message();
                    message.setOrderId(orderId);
                    message.setSenderId(senderId);
                    message.setType("text");
                    message.setContent(content);
                    message = messageRepository.save(message);

                    savedMessage = new LinkedHashMap<>();
                    savedMessage.put("_id", message.getId());
                    savedMessage.put("order_id", orderId);
                    savedMessage.put("sender_id", senderId);
                    savedMessage.put("type", "text");
                    savedMessage.put("content", content);
                    savedMessage.put("createdAt", message.getCreatedAt());
                }

                socketEventService.emitToOrder(orderId, "receive_message", savedMessage);

                orderRepository.findById(orderId).ifPresent(order -> {
                    String ownerId = userMapper.extractId(order.getUserId());
                    String partnerId = userMapper.extractId(order.getDeliveryPartnerId());
                    String recipientId = ownerId.equals(senderId) ? partnerId : ownerId;

                    if (recipientId != null) {
                        String senderName = "Partner";
                        if (ownerId.equals(senderId)) {
                            Map<String, Object> owner = userMapper.populateUser(ownerId, "name");
                            if (owner != null && owner.get("name") != null) {
                                String fullName = owner.get("name").toString();
                                senderName = fullName.split(" ")[0];
                            }
                        }

                        Map<String, Object> notification = new LinkedHashMap<>();
                        notification.put("orderId", orderId);
                        notification.put("senderName", senderName);
                        notification.put("content", "image".equals(type) ? "📷 Sent an image" : content);
                        socketEventService.emitToUser(recipientId, "new_chat_message", notification);
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                client.sendEvent("message_error", Map.of("error", "Failed to send message"));
            }
        });

        server.addEventListener("typing", Map.class, (client, data, ack) -> {
            String orderId = (String) data.get("orderId");
            socketEventService.emitToOrderExcept(client, orderId, "partner_typing", Map.of(
                    "userId", data.get("userId"),
                    "isTyping", data.get("isTyping")
            ));
        });

        server.addEventListener("status_update", Map.class, (client, data, ack) -> {
            String orderId = (String) data.get("orderId");
            socketEventService.emitToOrder(orderId, "order_status_changed", Map.of(
                    "status", data.get("status"),
                    "updatedBy", data.get("userId")
            ));
        });

        server.addEventListener("location_update", Map.class, (client, data, ack) -> {
            String orderId = (String) data.get("orderId");
            socketEventService.emitToOrderExcept(client, orderId, "partner_location", Map.of(
                    "lat", data.get("lat"),
                    "lng", data.get("lng")
            ));
        });

        server.addDisconnectListener(client ->
                System.out.println("Socket disconnected: " + client.getSessionId()));
    }
}
