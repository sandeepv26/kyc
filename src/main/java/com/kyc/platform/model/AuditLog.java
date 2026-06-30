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
@Document(collection = "audit_logs")
public class AuditLog {
    @Id
    private String id;
    private String userId;
    private String username;
    private String action; // USER_LOGIN, DOCUMENT_UPLOAD, CREDENTIAL_ISSUED, CONSENT_GRANTED, etc.
    private String details;
    private String ipAddress;
    private LocalDateTime timestamp;
}
