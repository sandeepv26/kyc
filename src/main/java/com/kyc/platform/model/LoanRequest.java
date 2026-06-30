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
@Document(collection = "loan_requests")
public class LoanRequest {
    @Id
    private String id;
    private String applicationId; // References ProductApplication
    private String customerId;
    private double amount;
    private int tenureMonths;
    private double interestRate;
    private String status; // PENDING, APPROVED, REJECTED
    private LocalDateTime createdAt;
}
