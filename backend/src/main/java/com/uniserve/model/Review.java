package com.uniserve.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Data
@Document(collection = "reviews")
@CompoundIndex(name = "order_reviewer_unique", def = "{'order_id': 1, 'reviewer_id': 1}", unique = true)
public class Review {

    @Id
    @JsonProperty("_id")
    private String id;

    @Field("order_id")
    private String orderId;
    @Field("reviewer_id")
    private String reviewerId;
    @Field("reviewee_id")
    private String revieweeId;
    @Field("reviewee_role")
    private String revieweeRole;
    private int rating;
    @Field("review_text")
    private String reviewText = "";
    @Field("reply_text")
    private String replyText = "";
    @Field("replied_at")
    private Instant repliedAt;

    @CreatedDate
    private Instant createdAt;
    @LastModifiedDate
    private Instant updatedAt;
}
