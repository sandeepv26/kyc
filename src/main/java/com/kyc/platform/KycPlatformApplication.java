package com.kyc.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

@SpringBootApplication
@EnableMongoAuditing
public class KycPlatformApplication {
    public static void main(String[] args) {
        SpringApplication.run(KycPlatformApplication.class, args);
    }
}
