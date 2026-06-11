package com.uniserve.repository;

import com.uniserve.model.Message;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MessageRepository extends MongoRepository<Message, String> {
    List<Message> findByOrderIdOrderByCreatedAtAsc(String orderId);
}
