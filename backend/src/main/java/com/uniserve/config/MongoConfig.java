package com.uniserve.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertCallback;
import com.uniserve.model.Order;

@Configuration
@EnableMongoAuditing
public class MongoConfig {

    @Bean
    BeforeConvertCallback<Order> orderBeforeConvert() {
        return (order, collection) -> {
            if (order.getRequestedPartnerIds() == null) {
                order.setRequestedPartnerIds(new java.util.ArrayList<>());
            }
            return order;
        };
    }
}
