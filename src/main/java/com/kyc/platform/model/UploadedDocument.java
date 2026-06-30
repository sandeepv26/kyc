package com.kyc.platform.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadedDocument {
    private String documentType; // PASSPORT, ADDRESS_PROOF, INCOME_PROOF, EMPLOYMENT_PROOF
    private String fileName;
    private String encryptedPath;
    private String contentType;
    private String fileHash; // SHA-256 hash of the original file
    private LocalDateTime uploadedAt;
}
