package com.uniserve.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "orders")
public class Order {

    @Id
    @JsonProperty("_id")
    private String id;

    @Field("user_id")
    private Object userId;
    @Field("delivery_partner_id")
    private Object deliveryPartnerId;
    @Field("requested_partner_ids")
    private List<Object> requestedPartnerIds = new ArrayList<>();

    @Field("pickup_type")
    private String pickupType;
    @Field("pickup_location")
    private String pickupLocation;
    @Field("delivery_hostel")
    private String deliveryHostel;
    @Field("delivery_room")
    private String deliveryRoom;
    @Field("is_prepaid")
    private boolean prepaid = false;
    @Field("item_details")
    private String itemDetails;
    @Field("special_instructions")
    private String specialInstructions = "";

    private double price;
    private double commission;
    @Field("delivery_earning")
    private double deliveryEarning;

    private String status = "pending";
    @Field("payment_method")
    private String paymentMethod = "online";
    @Field("payment_status")
    private String paymentStatus = "pending";

    @Field("razorpay_order_id")
    private String razorpayOrderId;
    @Field("razorpay_payment_id")
    private String razorpayPaymentId;

    @Field("accepted_at")
    private Instant acceptedAt;
    @Field("picked_at")
    private Instant pickedAt;
    @Field("delivered_at")
    private Instant deliveredAt;
    @Field("response_time")
    private Double responseTime;

    @CreatedDate
    private Instant createdAt;
    @LastModifiedDate
    private Instant updatedAt;
}
