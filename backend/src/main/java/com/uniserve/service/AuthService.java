package com.uniserve.service;

import com.uniserve.config.UniServeProperties;
import com.uniserve.exception.ApiException;
import com.uniserve.model.User;
import com.uniserve.repository.UserRepository;
import com.uniserve.security.JwtTokenProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final UniServeProperties properties;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider, UniServeProperties properties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.properties = properties;
    }

    public Map<String, Object> signup(Map<String, String> body) {
        String name = body.get("name");
        String email = body.get("email").toLowerCase();
        String password = body.get("password");
        String enrollmentNo = body.get("enrollment_no");
        String hostel = body.get("hostel");
        String roomNo = body.get("room_no");
        String phone = body.get("phone");

        String domain = properties.getUniversityEmailDomain();
        if (!email.endsWith("@" + domain)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Only university email addresses (@" + domain + ") are allowed");
        }

        if (userRepository.findByEmail(email).isPresent()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "An account with this email already exists");
        }
        if (userRepository.findByPhone(phone).isPresent()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This phone number is already registered");
        }
        if (userRepository.findByEnrollmentNo(enrollmentNo).isPresent()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enrollment number already registered");
        }

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setEnrollmentNo(enrollmentNo);
        user.setPhone(phone);
        user.setHostel(hostel != null ? hostel : "");
        user.setRoomNo(roomNo != null ? roomNo : "");
        user.setProfileComplete(name != null && enrollmentNo != null && phone != null
                && hostel != null && roomNo != null && !hostel.isEmpty() && !roomNo.isEmpty());
        user.setLastActive(Instant.now());

        user = userRepository.save(user);
        return authResponse(user, true);
    }

    public Map<String, Object> login(Map<String, String> body) {
        String email = body.get("email");
        String password = body.get("password");

        if (email == null || password == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email and password are required");
        }

        User user = userRepository.findByEmail(email.toLowerCase())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        return authResponse(user, false);
    }

    private Map<String, Object> authResponse(User user, boolean isSignup) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("_id", user.getId());
        response.put("name", user.getName());
        response.put("email", user.getEmail());
        response.put("enrollment_no", user.getEnrollmentNo());
        response.put("phone", user.getPhone());
        response.put("hostel", user.getHostel());
        response.put("room_no", user.getRoomNo());
        response.put("profile_complete", user.isProfileComplete());
        response.put("name_changed_once", user.isNameChangedOnce());
        if (!isSignup) {
            response.put("rating", user.getRating());
            response.put("total_deliveries", user.getTotalDeliveries());
            response.put("is_available", user.isAvailable());
        }
        response.put("token", jwtTokenProvider.generateToken(user.getId()));
        return response;
    }
}
