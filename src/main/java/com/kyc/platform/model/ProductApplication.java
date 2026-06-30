package com.kyc.platform.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "product_applications")
public class ProductApplication {
    @Id
    private String id;
    private String customerId;
    private String customerName;
    private String productType; // SAVINGS_ACCOUNT, CREDIT_CARD, MORTGAGE, LOAN
    private String status; // PENDING, APPROVED, REJECTED
    private List<String> requiredCredentials; // ["IDENTITY", "INCOME"] etc.
    private String consentId; // Reference to the Consent request
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
