package com.uniserve.service;

import com.uniserve.model.Order;
import com.uniserve.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final OrderRepository orderRepository;

    public AnalyticsService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public Map<String, Object> getDemand() {
        Instant thirtyDaysAgo = Instant.now().minus(30, ChronoUnit.DAYS);
        List<Order> orders = orderRepository.findByStatusAndCreatedAtGreaterThanEqual("delivered", thirtyDaysAgo);

        int[] hourCounts = new int[24];
        for (Order o : orders) {
            if (o.getCreatedAt() != null) {
                int hour = o.getCreatedAt().atZone(ZoneId.systemDefault()).getHour();
                hourCounts[hour]++;
            }
        }

        List<Map<String, Object>> peakHours = new ArrayList<>();
        for (int h = 0; h < 24; h++) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("hour", h);
            entry.put("count", hourCounts[h]);
            peakHours.add(entry);
        }
        peakHours.sort((a, b) -> Integer.compare((int) b.get("count"), (int) a.get("count")));
        peakHours = peakHours.subList(0, Math.min(5, peakHours.size()));

        Map<String, Integer> outletMap = new HashMap<>();
        for (Order o : orders) {
            if ("outlet".equals(o.getPickupType())) {
                outletMap.merge(o.getPickupLocation(), 1, Integer::sum);
            }
        }
        List<Map<String, Object>> popularOutlets = outletMap.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", e.getKey());
                    m.put("count", e.getValue());
                    return m;
                })
                .sorted((a, b) -> Integer.compare((int) b.get("count"), (int) a.get("count")))
                .collect(Collectors.toList());

        Map<String, Integer> hostelMap = new HashMap<>();
        for (Order o : orders) {
            hostelMap.merge(o.getDeliveryHostel(), 1, Integer::sum);
        }
        List<Map<String, Object>> busyHostels = hostelMap.entrySet().stream()
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("hostel", e.getKey());
                    m.put("count", e.getValue());
                    return m;
                })
                .sorted((a, b) -> Integer.compare((int) b.get("count"), (int) a.get("count")))
                .limit(5)
                .collect(Collectors.toList());

        int currentHour = Instant.now().atZone(ZoneId.systemDefault()).getHour();
        int currentCount = hourCounts[currentHour];
        double avgCount = Arrays.stream(hourCounts).average().orElse(0);
        boolean isCurrentlyPeak = currentCount > avgCount * 1.5;

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("peakHours", peakHours);
        response.put("popularOutlets", popularOutlets);
        response.put("busyHostels", busyHostels);
        response.put("isCurrentlyPeak", isCurrentlyPeak);
        response.put("demandMessage", isCurrentlyPeak
                ? "🔥 High demand right now! Go online to earn more 💸"
                : "📊 Moderate demand. A good time to start delivering!");
        response.put("totalOrdersAnalyzed", orders.size());
        return response;
    }
}
