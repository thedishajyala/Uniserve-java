package com.uniserve.controller;

import com.uniserve.model.User;
import com.uniserve.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getProfile(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(userService.getProfile(user));
    }

    @PutMapping("/profile")
    public ResponseEntity<Map<String, Object>> updateProfile(@AuthenticationPrincipal User user,
                                                              @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(userService.updateProfile(user, body));
    }

    @PostMapping("/toggle-availability")
    public ResponseEntity<Map<String, Object>> toggleAvailability(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(userService.toggleAvailability(user));
    }

    @GetMapping("/earnings")
    public ResponseEntity<Map<String, Object>> getEarnings(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(userService.getEarnings(user));
    }

    @GetMapping("/online")
    public ResponseEntity<List<Map<String, Object>>> getOnline(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(userService.getOnlineUsers(user));
    }
}
