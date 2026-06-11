package com.uniserve.controller;

import com.uniserve.model.Message;
import com.uniserve.model.User;
import com.uniserve.service.MessageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadImage(@AuthenticationPrincipal User user,
                                                            @RequestParam("image") MultipartFile image,
                                                            @RequestParam("order_id") String orderId) throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED).body(messageService.uploadImage(user, image, orderId));
    }

    @PostMapping("/upload-voice")
    public ResponseEntity<Map<String, Object>> uploadVoice(@AuthenticationPrincipal User user,
                                                            @RequestParam("audio") MultipartFile audio,
                                                            @RequestParam("order_id") String orderId) throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED).body(messageService.uploadVoice(user, audio, orderId));
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<List<Message>> getMessages(@PathVariable String orderId) {
        return ResponseEntity.ok(messageService.getMessages(orderId));
    }
}
