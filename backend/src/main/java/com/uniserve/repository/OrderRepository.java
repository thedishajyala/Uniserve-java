package com.uniserve.repository;

import com.uniserve.model.Order;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.Instant;
import java.util.List;

public interface OrderRepository extends MongoRepository<Order, String> {
    List<Order> findByUserIdOrderByCreatedAtDesc(String userId);
    List<Order> findByDeliveryPartnerIdOrderByCreatedAtDesc(String partnerId);
    List<Order> findByRequestedPartnerIdsContainingAndStatus(String partnerId, String status);

    @Query("{ 'delivery_partner_id': ?0, 'status': 'delivered', 'delivered_at': { $gte: ?1 } }")
    List<Order> findDeliveredByPartnerSince(String partnerId, Instant since);

    List<Order> findByStatusAndCreatedAtGreaterThanEqual(String status, Instant since);
}
