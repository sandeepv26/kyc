package com.kyc.platform.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "credentials")
public class Credential {
    @Id
    private String id;
    private String customerId;
    private String issuerId;
    private String issuerName;
    private String credentialType; // IDENTITY, INCOME, ADDRESS, EMPLOYMENT
    private Map<String, String> claims; // Key-value claims (e.g. passportNumber, monthlySalary, etc.)
    private String signature; // Simulated or actual cryptographic signature
    private String blockchainTxId; // Reference to the blockchain transaction ID
    private String credentialHash; // SHA-256 hash of the claims and signature
    private LocalDateTime issuanceDate;
    private LocalDateTime expirationDate;
    private String status; // ACTIVE, REVOKED, EXPIRED
}
