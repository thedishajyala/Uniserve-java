package com.uniserve.service;

import com.uniserve.config.UniServeProperties;
import com.uniserve.exception.ApiException;
import com.uniserve.model.Message;
import com.uniserve.model.User;
import com.uniserve.repository.MessageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class MessageService {

    private static final Pattern ALLOWED_EXT = Pattern.compile("(?i)\\.(jpeg|jpg|png|gif|webp|webm|mp3|ogg|wav|m4a)$");

    private final MessageRepository messageRepository;
    private final UniServeProperties properties;

    public MessageService(MessageRepository messageRepository, UniServeProperties properties) {
        this.messageRepository = messageRepository;
        this.properties = properties;
    }

    public Map<String, Object> uploadImage(User user, MultipartFile file, String orderId) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No image uploaded");
        }
        if (orderId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "order_id is required");
        }

        String filename = saveFile(file);
        String imageUrl = "/uploads/" + filename;

        Message message = new Message();
        message.setOrderId(orderId);
        message.setSenderId(user.getId());
        message.setType("image");
        message.setContent("");
        message.setImageUrl(imageUrl);
        message = messageRepository.save(message);

        Map<String, Object> msgMap = new LinkedHashMap<>();
        msgMap.put("_id", message.getId());
        msgMap.put("order_id", orderId);
        msgMap.put("sender_id", user.getId());
        msgMap.put("type", "image");
        msgMap.put("image_url", imageUrl);
        msgMap.put("content", "");
        msgMap.put("createdAt", message.getCreatedAt());

        return Map.of("message", msgMap);
    }

    public Map<String, Object> uploadVoice(User user, MultipartFile file, String orderId) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No audio uploaded");
        }
        if (orderId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "order_id is required");
        }

        String filename = saveFile(file);
        String voiceUrl = "/uploads/" + filename;

        Message message = new Message();
        message.setOrderId(orderId);
        message.setSenderId(user.getId());
        message.setType("voice");
        message.setContent("");
        message.setVoiceUrl(voiceUrl);
        message = messageRepository.save(message);

        Map<String, Object> msgMap = new LinkedHashMap<>();
        msgMap.put("_id", message.getId());
        msgMap.put("order_id", orderId);
        msgMap.put("sender_id", user.getId());
        msgMap.put("type", "voice");
        msgMap.put("voice_url", voiceUrl);
        msgMap.put("content", "");
        msgMap.put("createdAt", message.getCreatedAt());

        return Map.of("message", msgMap);
    }

    public List<Message> getMessages(String orderId) {
        return messageRepository.findByOrderIdOrderByCreatedAtAsc(orderId);
    }

    private String saveFile(MultipartFile file) throws IOException {
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
        String ext = "";
        int dot = originalName.lastIndexOf('.');
        if (dot >= 0) ext = originalName.substring(dot);

        if (!ALLOWED_EXT.matcher(ext).find()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File type not allowed");
        }

        Path uploadsDir = Paths.get(properties.getUploadsDir());
        Files.createDirectories(uploadsDir);

        String unique = System.currentTimeMillis() + "-" + Math.round(Math.random() * 1e6) + ext;
        Path target = uploadsDir.resolve(unique);
        Files.copy(file.getInputStream(), target);
        return unique;
    }
}
