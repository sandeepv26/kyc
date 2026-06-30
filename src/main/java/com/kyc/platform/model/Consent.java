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
@Document(collection = "consents")
public class Consent {
    @Id
    private String id;
    private String customerId;
    private String requestorId; // User ID or Bank identifier
    private String requestorName; // e.g. "Acme Bank Mortgage Dept"
    private List<String> requestedCredentials; // ["IDENTITY", "INCOME", "ADDRESS", "EMPLOYMENT"]
    private String status; // PENDING, APPROVED, REJECTED, REVOKED
    private String purpose; // e.g., "Home Loan Application"
    private String blockchainTxId; // Transaction hash when written to blockchain
    private LocalDateTime expirationDate;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
