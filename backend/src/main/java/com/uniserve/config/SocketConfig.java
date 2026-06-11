package com.uniserve.config;

import com.corundumstudio.socketio.Configuration;
import com.corundumstudio.socketio.SocketIOServer;
import com.uniserve.service.SocketEventService;
import com.uniserve.socket.ChatSocketHandler;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Lazy;

@org.springframework.context.annotation.Configuration
public class SocketConfig {

    @Value("${server.port}")
    private int serverPort;

    private SocketIOServer socketIOServer;

    @Bean
    @Lazy
    public SocketIOServer socketIOServer(UniServeProperties properties,
                                         ChatSocketHandler chatSocketHandler,
                                         SocketEventService socketEventService) {
        Configuration config = new Configuration();
        int socketPort = properties.getSocketPort() > 0 ? properties.getSocketPort() : serverPort;
        config.setPort(socketPort);
        config.setContext("/socket.io");
        config.setOrigin(String.join(",", properties.getAllowedOrigins()));
        config.setAllowCustomRequests(true);

        socketIOServer = new SocketIOServer(config);
        chatSocketHandler.registerListeners(socketIOServer);
        socketEventService.setSocketIOServer(socketIOServer);
        socketIOServer.start();
        System.out.println("📡 Signal Tower: Socket.IO running on port " + socketPort);
        return socketIOServer;
    }

    @PreDestroy
    public void stopSocketIOServer() {
        if (socketIOServer != null) {
            socketIOServer.stop();
        }
    }
}
