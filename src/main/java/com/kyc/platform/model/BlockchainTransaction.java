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
@Document(collection = "blockchain_transactions")
public class BlockchainTransaction {
    @Id
    private String id;
    private String txId; // Unique transaction hash
    private int blockNumber; // Block index
    private String type; // CREDENTIAL_HASH, CONSENT_HASH
    private String hashValue; // SHA-256 hash stored on blockchain
    private String issuer; // User ID or Name of issuer / participant
    private String details;
    private LocalDateTime timestamp;
}
