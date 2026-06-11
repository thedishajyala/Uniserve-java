package com.uniserve.service;

import com.uniserve.model.User;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class MatchingEngine {

    private static final List<String> BOYS_HOSTELS = List.of(
            "C1", "C2", "C3", "C4", "C5", "C6", "C7", "C8", "C9", "C10",
            "C11", "C12", "C13", "C14", "C15"
    );
    private static final List<String> GIRLS_HOSTELS = List.of("D1", "D2", "D3", "D4", "D5", "D6");

    private final UserMapper userMapper;

    public MatchingEngine(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    private String getHostelBlock(String hostel) {
        if (BOYS_HOSTELS.contains(hostel)) return "boys";
        if (GIRLS_HOSTELS.contains(hostel)) return "girls";
        return "unknown";
    }

    private double proximityScore(String partnerHostel, String deliveryHostel) {
        if (Objects.equals(partnerHostel, deliveryHostel)) return 1.0;
        String partnerBlock = getHostelBlock(partnerHostel);
        String deliveryBlock = getHostelBlock(deliveryHostel);
        if (partnerBlock.equals(deliveryBlock) && !"unknown".equals(partnerBlock)) return 0.6;
        return 0.2;
    }

    private double responseSpeedScore(double avgResponseTime) {
        double capped = Math.min(avgResponseTime, 30);
        return 1 - capped / 30;
    }

    private double calcSuccessRate(int totalDeliveries, int successfulDeliveries) {
        if (totalDeliveries == 0) return 0.8;
        return (double) successfulDeliveries / totalDeliveries;
    }

    private double normalizeRating(double rating) {
        return (rating - 1) / 4;
    }

    public double scorePartner(User partner, String deliveryHostel) {
        double rScore = normalizeRating(partner.getRating());
        double pScore = proximityScore(partner.getHostel(), deliveryHostel);
        double rsScore = responseSpeedScore(partner.getAvgResponseTime());
        double srScore = calcSuccessRate(partner.getTotalDeliveries(), partner.getSuccessfulDeliveries());
        double score = 0.4 * rScore + 0.3 * pScore + 0.2 * rsScore + 0.1 * srScore;
        return Math.round(score * 1000.0) / 1000.0;
    }

    public List<Map<String, Object>> rankPartners(List<User> partners, String deliveryHostel) {
        List<Map<String, Object>> scored = partners.stream()
                .map(partner -> {
                    Map<String, Object> map = userMapper.toPublicMap(partner);
                    map.put("ai_score", scorePartner(partner, deliveryHostel));
                    return map;
                })
                .sorted((a, b) -> Double.compare((Double) b.get("ai_score"), (Double) a.get("ai_score")))
                .collect(Collectors.toList());

        if (!scored.isEmpty()) {
            scored.get(0).put("best_match", true);
        }
        return scored;
    }
}
