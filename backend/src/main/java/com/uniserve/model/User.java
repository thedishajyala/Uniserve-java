package com.uniserve.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Data
@Document(collection = "users")
public class User {

    @Id
    @JsonProperty("_id")
    private String id;

    private String name;
    @Indexed(unique = true)
    private String email;
    @JsonIgnore
    private String password;
    private String phone;
    @Field("enrollment_no")
    private String enrollmentNo;
    private String hostel = "";
    @Field("room_no")
    private String roomNo = "";
    @Field("profile_complete")
    private boolean profileComplete = false;
    @Field("name_changed_once")
    private boolean nameChangedOnce = false;

    private double rating = 0.0;
    @Field("total_reviews")
    private int totalReviews = 0;
    @Field("total_deliveries")
    private int totalDeliveries = 0;
    @Field("successful_deliveries")
    private int successfulDeliveries = 0;
    @Field("avg_response_time")
    private double avgResponseTime = 5;
    @Field("total_earnings")
    private double totalEarnings = 0;
    @Field("today_earnings")
    private double todayEarnings = 0;
    @Field("is_available")
    private boolean available = false;
    @Field("last_active")
    private Instant lastActive = Instant.now();

    @CreatedDate
    private Instant createdAt;
    @LastModifiedDate
    private Instant updatedAt;
}
