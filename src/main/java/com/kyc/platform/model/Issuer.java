package com.kyc.platform.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "issuers")
public class Issuer {
    @Id
    private String id;
    private String userId;
    private String name;
    private String institutionType; // GOVERNMENT, BANK, UTILITY, EMPLOYER
    private boolean isApproved; // Whether Admin has approved them to issue credentials
    private LocalDateTime createdAt;
}
