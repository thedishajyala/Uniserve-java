package com.uniserve.service;

import com.corundumstudio.socketio.SocketIOClient;
import com.corundumstudio.socketio.SocketIOServer;
import org.springframework.stereotype.Service;

@Service
public class SocketEventService {

    private SocketIOServer socketIOServer;

    public void setSocketIOServer(SocketIOServer socketIOServer) {
        this.socketIOServer = socketIOServer;
    }

    public void emitToUser(String userId, String event, Object data) {
        if (socketIOServer != null) {
            socketIOServer.getRoomOperations("user_" + userId).sendEvent(event, data);
        }
    }

    public void emitToOrder(String orderId, String event, Object data) {
        if (socketIOServer != null) {
            socketIOServer.getRoomOperations("order_" + orderId).sendEvent(event, data);
        }
    }

    public void emitToOrderExcept(SocketIOClient sender, String orderId, String event, Object data) {
        if (socketIOServer != null) {
            for (SocketIOClient client : socketIOServer.getRoomOperations("order_" + orderId).getClients()) {
                if (!client.getSessionId().equals(sender.getSessionId())) {
                    client.sendEvent(event, data);
                }
            }
        }
    }
}
