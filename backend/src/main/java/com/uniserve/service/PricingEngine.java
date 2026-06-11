package com.uniserve.service;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
public class PricingEngine {

    public Map<String, Double> calculatePricing(String pickupType, String pickupLocation) {
        Map<String, Double> result = new HashMap<>();
        result.put("price", 49.0);
        result.put("commission", 0.0);
        result.put("delivery_earning", 49.0);
        return result;
    }

    public Map<String, Object> validateGate3IsParcel(String pickupLocation, String itemDetails) {
        Map<String, Object> result = new HashMap<>();
        result.put("valid", true);
        result.put("parcelOnly", "Gate 3".equals(pickupLocation));
        return result;
    }
}
