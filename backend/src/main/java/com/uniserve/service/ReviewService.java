package com.uniserve.service;

import com.uniserve.exception.ApiException;
import com.uniserve.model.Order;
import com.uniserve.model.Review;
import com.uniserve.model.User;
import com.uniserve.repository.OrderRepository;
import com.uniserve.repository.ReviewRepository;
import com.uniserve.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public ReviewService(ReviewRepository reviewRepository, OrderRepository orderRepository,
                         UserRepository userRepository, UserMapper userMapper) {
        this.reviewRepository = reviewRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    public Map<String, Object> addReview(User user, Map<String, Object> body) {
        String orderId = (String) body.get("order_id");
        Number ratingNum = (Number) body.get("rating");
        String reviewText = body.get("review_text") != null ? (String) body.get("review_text") : "";

        if (orderId == null || ratingNum == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Rating and order ID are required");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));

        if (!"delivered".equals(order.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Order must be delivered before reviewing");
        }

        String userId = userMapper.extractId(order.getUserId());
        String partnerId = userMapper.extractId(order.getDeliveryPartnerId());
        boolean isRequester = userId.equals(user.getId());
        boolean isPartner = partnerId != null && partnerId.equals(user.getId());

        if (!isRequester && !isPartner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You were not involved in this order");
        }

        String revieweeId = isRequester ? partnerId : userId;
        String revieweeRole = isRequester ? "partner" : "requester";

        if (revieweeId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No one to review");
        }

        if (reviewRepository.findByOrderIdAndReviewerId(orderId, user.getId()).isPresent()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You have already reviewed this order");
        }

        Review review = new Review();
        review.setOrderId(orderId);
        review.setReviewerId(user.getId());
        review.setRevieweeId(revieweeId);
        review.setRevieweeRole(revieweeRole);
        review.setRating(ratingNum.intValue());
        review.setReviewText(reviewText);
        review = reviewRepository.save(review);

        List<Review> allReviews = reviewRepository.findByRevieweeIdOrderByCreatedAtDesc(revieweeId);
        double avgRating = allReviews.stream().mapToInt(Review::getRating).average().orElse(0);
        User reviewee = userRepository.findById(revieweeId).orElseThrow();
        reviewee.setRating(Math.round(avgRating * 10.0) / 10.0);
        reviewee.setTotalReviews(allReviews.size());
        userRepository.save(reviewee);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("review", reviewToMap(review));
        response.put("message", "Review submitted! ✅");
        return response;
    }

    public Map<String, Object> replyToReview(User user, String reviewId, Map<String, String> body) {
        String replyText = body.get("reply_text");
        if (replyText == null || replyText.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reply text is required");
        }

        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Review not found"));

        if (!review.getRevieweeId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the recipient of the review can reply");
        }

        review.setReplyText(replyText);
        review.setRepliedAt(Instant.now());
        review = reviewRepository.save(review);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("review", reviewToMap(review));
        response.put("message", "Reply submitted! 💬");
        return response;
    }

    public List<Map<String, Object>> getPartnerReviews(String partnerId) {
        return reviewRepository.findByRevieweeIdOrderByCreatedAtDesc(partnerId).stream()
                .limit(20)
                .map(this::reviewToMapWithReviewer)
                .toList();
    }

    private Map<String, Object> reviewToMap(Review review) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("_id", review.getId());
        map.put("order_id", review.getOrderId());
        map.put("reviewer_id", review.getReviewerId());
        map.put("reviewee_id", review.getRevieweeId());
        map.put("reviewee_role", review.getRevieweeRole());
        map.put("rating", review.getRating());
        map.put("review_text", review.getReviewText());
        map.put("reply_text", review.getReplyText());
        map.put("replied_at", review.getRepliedAt());
        map.put("createdAt", review.getCreatedAt());
        map.put("updatedAt", review.getUpdatedAt());
        return map;
    }

    private Map<String, Object> reviewToMapWithReviewer(Review review) {
        Map<String, Object> map = reviewToMap(review);
        map.put("reviewer_id", userMapper.populateUser(review.getReviewerId(), "name", "hostel"));
        return map;
    }
}
