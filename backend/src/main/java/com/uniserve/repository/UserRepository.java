package com.uniserve.repository;

import com.uniserve.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends MongoRepository<User, String> {
    Optional<User> findByEmail(String email);
    Optional<User> findByEnrollmentNo(String enrollmentNo);
    Optional<User> findByPhone(String phone);
    List<User> findByAvailableTrueAndIdNot(String id);
    List<User> findByAvailableTrueAndProfileCompleteTrueAndIdNot(String id);
}
