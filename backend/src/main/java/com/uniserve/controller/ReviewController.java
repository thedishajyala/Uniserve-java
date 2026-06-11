package com.uniserve.controller;

import com.uniserve.model.User;
import com.uniserve.service.ReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/add")
    public ResponseEntity<Map<String, Object>> addReview(@AuthenticationPrincipal User user,
                                                          @RequestBody Map<String, Object> body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.addReview(user, body));
    }

    @PostMapping("/{reviewId}/reply")
    public ResponseEntity<Map<String, Object>> replyToReview(@AuthenticationPrincipal User user,
                                                              @PathVariable String reviewId,
                                                              @RequestBody Map<String, String> body) {
        return ResponseEntity.ok(reviewService.replyToReview(user, reviewId, body));
    }

    @GetMapping("/partner/{partnerId}")
    public ResponseEntity<List<Map<String, Object>>> getPartnerReviews(@PathVariable String partnerId) {
        return ResponseEntity.ok(reviewService.getPartnerReviews(partnerId));
    }
}
