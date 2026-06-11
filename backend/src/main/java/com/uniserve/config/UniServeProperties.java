package com.uniserve.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "uniserve")
@Getter
@Setter
public class UniServeProperties {
    private String jwtSecret;
    private String universityEmailDomain;
    private String razorpayKeyId;
    private String razorpayKeySecret;
    private String uploadsDir;
    private List<String> allowedOrigins;
    private int socketPort;
}
