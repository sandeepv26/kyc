package com.kyc.platform.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "customers")
public class Customer {
    @Id
    private String id;
    private String userId;
    private String fullName;
    private String email;
    private String phone;
    private String passportNumber;
    private String address;
    private KycStatus kycStatus; // NOT_STARTED, PENDING, VERIFIED, REJECTED
    
    @Builder.Default
    private List<UploadedDocument> uploadedDocuments = new ArrayList<>();
    
    private LocalDateTime createdAt;
}
