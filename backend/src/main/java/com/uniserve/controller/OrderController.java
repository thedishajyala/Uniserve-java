package com.uniserve.controller;

import com.uniserve.model.User;
import com.uniserve.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/create-payment")
    public ResponseEntity<Map<String, Object>> createPayment(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(orderService.createPayment(body.get("pickup_type"), body.get("pickup_location")));
    }

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createOrder(@AuthenticationPrincipal User user,
                                                            @RequestBody Map<String, Object> body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(user, body));
    }

    @GetMapping("/partners/{orderId}")
    public ResponseEntity<Map<String, Object>> getPartners(@AuthenticationPrincipal User user,
                                                              @PathVariable String orderId) {
        return ResponseEntity.ok(orderService.getPartners(user, orderId));
    }

    @PostMapping("/request")
    public ResponseEntity<Map<String, Object>> requestPartner(@AuthenticationPrincipal User user,
                                                               @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(orderService.requestPartner(user, body));
    }

    @PostMapping("/respond")
    public ResponseEntity<Map<String, Object>> respondToOrder(@AuthenticationPrincipal User user,
                                                               @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(orderService.respondToOrder(user, body));
    }

    @GetMapping("/incoming")
    public ResponseEntity<List<Map<String, Object>>> getIncoming(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(orderService.getIncomingRequests(user));
    }

    @PostMapping("/status")
    public ResponseEntity<Map<String, Object>> updateStatus(@AuthenticationPrincipal User user,
                                                              @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(orderService.updateStatus(user, body));
    }

    @PostMapping("/settle-payment")
    public ResponseEntity<Map<String, Object>> settlePayment(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(orderService.settlePayment(body));
    }

    @PostMapping("/cancel")
    public ResponseEntity<Map<String, Object>> cancelOrder(@AuthenticationPrincipal User user,
                                                            @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(orderService.cancelOrder(user, body));
    }

    @GetMapping("/my-orders")
    public ResponseEntity<List<Map<String, Object>>> getMyOrders(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(orderService.getMyOrders(user));
    }

    @GetMapping("/my-deliveries")
    public ResponseEntity<List<Map<String, Object>>> getMyDeliveries(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(orderService.getMyDeliveries(user));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<Map<String, Object>> getOrderById(@AuthenticationPrincipal User user,
                                                              @PathVariable String orderId) {
        return ResponseEntity.ok(orderService.getOrderById(user, orderId));
    }
}
