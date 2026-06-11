package com.uniserve.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Data
@Document(collection = "messages")
public class Message {

    @Id
    @JsonProperty("_id")
    private String id;

    @Field("order_id")
    @JsonProperty("order_id")
    private String orderId;
    @Field("sender_id")
    @JsonProperty("sender_id")
    private String senderId;
    private String type = "text";
    private String content = "";
    @Field("image_url")
    @JsonProperty("image_url")
    private String imageUrl;
    @Field("voice_url")
    @JsonProperty("voice_url")
    private String voiceUrl;
    private boolean read = false;

    @CreatedDate
    private Instant createdAt;
    @LastModifiedDate
    private Instant updatedAt;
}
