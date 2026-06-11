package com.uniserve.repository;

import com.uniserve.model.Review;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends MongoRepository<Review, String> {
    Optional<Review> findByOrderIdAndReviewerId(String orderId, String reviewerId);
    List<Review> findByRevieweeIdOrderByCreatedAtDesc(String revieweeId);
}
