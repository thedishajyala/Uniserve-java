package com.uniserve;

import com.uniserve.config.UniServeProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(UniServeProperties.class)
public class UniServeApplication {

    public static void main(String[] args) {
        SpringApplication.run(UniServeApplication.class, args);
    }
}
