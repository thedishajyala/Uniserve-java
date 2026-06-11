package com.uniserve.service;

import com.uniserve.model.User;
import com.uniserve.repository.UserRepository;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class UserMapper {

    private final UserRepository userRepository;

    public UserMapper(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Map<String, Object> toPublicMap(User user) {
        if (user == null) return null;
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("_id", user.getId());
        map.put("name", user.getName());
        map.put("email", user.getEmail());
        map.put("phone", user.getPhone());
        map.put("enrollment_no", user.getEnrollmentNo());
        map.put("hostel", user.getHostel());
        map.put("room_no", user.getRoomNo());
        map.put("profile_complete", user.isProfileComplete());
        map.put("name_changed_once", user.isNameChangedOnce());
        map.put("rating", user.getRating());
        map.put("total_reviews", user.getTotalReviews());
        map.put("total_deliveries", user.getTotalDeliveries());
        map.put("successful_deliveries", user.getSuccessfulDeliveries());
        map.put("avg_response_time", user.getAvgResponseTime());
        map.put("total_earnings", user.getTotalEarnings());
        map.put("today_earnings", user.getTodayEarnings());
        map.put("is_available", user.isAvailable());
        map.put("last_active", user.getLastActive());
        map.put("createdAt", user.getCreatedAt());
        map.put("updatedAt", user.getUpdatedAt());
        return map;
    }

    public Map<String, Object> toPublicMap(User user, String... fields) {
        Map<String, Object> full = toPublicMap(user);
        if (full == null || fields.length == 0) return full;
        Set<String> allowed = Set.of(fields);
        Map<String, Object> filtered = new LinkedHashMap<>();
        filtered.put("_id", full.get("_id"));
        for (String field : allowed) {
            if (full.containsKey(field)) {
                filtered.put(field, full.get(field));
            }
        }
        return filtered;
    }

    public Map<String, Object> populateUser(String userId, String... fields) {
        if (userId == null) return null;
        return userRepository.findById(userId)
                .map(u -> fields.length > 0 ? toPublicMap(u, fields) : toPublicMap(u))
                .orElse(null);
    }

    public List<Map<String, Object>> populateUsers(List<?> ids, String... fields) {
        if (ids == null) return List.of();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object id : ids) {
            String userId = extractId(id);
            if (userId != null) {
                Map<String, Object> populated = populateUser(userId, fields);
                if (populated != null) result.add(populated);
            }
        }
        return result;
    }

    public String extractId(Object value) {
        if (value == null) return null;
        if (value instanceof String s) return s;
        if (value instanceof Map<?, ?> map) {
            Object id = map.get("_id");
            return id != null ? id.toString() : null;
        }
        return value.toString();
    }
}
