package com.uniserve.service;

import com.uniserve.exception.ApiException;
import com.uniserve.model.Order;
import com.uniserve.model.User;
import com.uniserve.repository.OrderRepository;
import com.uniserve.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, OrderRepository orderRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.userMapper = userMapper;
    }

    public Map<String, Object> getProfile(User user) {
        return userMapper.toPublicMap(user);
    }

    public Map<String, Object> updateProfile(User user, Map<String, String> body) {
        if (body.containsKey("name") && body.get("name") != null && !body.get("name").equals(user.getName())) {
            if (user.isNameChangedOnce()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "You can only change your name once");
            }
            user.setName(body.get("name"));
            user.setNameChangedOnce(true);
        }
        if (body.containsKey("hostel") && body.get("hostel") != null) user.setHostel(body.get("hostel"));
        if (body.containsKey("room_no") && body.get("room_no") != null) user.setRoomNo(body.get("room_no"));
        if (body.containsKey("enrollment_no") && body.get("enrollment_no") != null) user.setEnrollmentNo(body.get("enrollment_no"));
        if (body.containsKey("phone") && body.get("phone") != null) user.setPhone(body.get("phone"));

        user.setProfileComplete(user.getName() != null && user.getEnrollmentNo() != null
                && user.getHostel() != null && user.getRoomNo() != null && user.getPhone() != null
                && !user.getHostel().isEmpty() && !user.getRoomNo().isEmpty());
        user.setLastActive(Instant.now());

        return userMapper.toPublicMap(userRepository.save(user));
    }

    public Map<String, Object> toggleAvailability(User user) {
        if (!user.isProfileComplete()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Complete your profile before going online");
        }
        user.setAvailable(!user.isAvailable());
        user.setLastActive(Instant.now());
        userRepository.save(user);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("is_available", user.isAvailable());
        response.put("message", user.isAvailable()
                ? "You are now online and accepting deliveries!"
                : "You are now offline");
        return response;
    }

    public Map<String, Object> getEarnings(User user) {
        Instant today = Instant.now().truncatedTo(ChronoUnit.DAYS);
        Instant weekAgo = Instant.now().minus(7, ChronoUnit.DAYS);

        List<Order> todayDeliveries = orderRepository.findDeliveredByPartnerSince(user.getId(), today);
        List<Order> weekDeliveries = orderRepository.findDeliveredByPartnerSince(user.getId(), weekAgo);

        double todayEarnings = todayDeliveries.stream().mapToDouble(Order::getDeliveryEarning).sum();
        double weekEarnings = weekDeliveries.stream().mapToDouble(Order::getDeliveryEarning).sum();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("total_earnings", user.getTotalEarnings());
        response.put("today_earnings", todayEarnings);
        response.put("week_earnings", weekEarnings);
        response.put("total_deliveries", user.getTotalDeliveries());
        response.put("successful_deliveries", user.getSuccessfulDeliveries());
        response.put("rating", user.getRating());
        return response;
    }

    public List<Map<String, Object>> getOnlineUsers(User currentUser) {
        return userRepository.findByAvailableTrueAndIdNot(currentUser.getId()).stream()
                .limit(3)
                .map(u -> userMapper.toPublicMap(u, "name", "rating", "hostel", "total_deliveries", "total_reviews"))
                .toList();
    }
}
