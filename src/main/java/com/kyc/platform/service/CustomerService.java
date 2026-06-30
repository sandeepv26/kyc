package com.kyc.platform.service;

import com.kyc.platform.model.*;
import com.kyc.platform.repository.ConsentRepository;
import com.kyc.platform.repository.CredentialRepository;
import com.kyc.platform.repository.CustomerRepository;
import com.kyc.platform.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CredentialRepository credentialRepository;
    private final ConsentRepository consentRepository;
    private final UserRepository userRepository;
    private final EncryptedStorageService storageService;
    private final BlockchainService blockchainService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public Customer getCustomerByUserId(String userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Customer profile not found for user: " + userId));
    }

    public Customer uploadDocument(String userId, MultipartFile file, String documentType) throws Exception {
        Customer customer = getCustomerByUserId(userId);
        
        // Encrypt and store the file physically
        String encryptedPath = storageService.storeFile(file, documentType, customer.getId());
        String originalFileHash = storageService.calculateHash(file);

        // Build document metadata
        UploadedDocument doc = UploadedDocument.builder()
                .documentType(documentType) // PASSPORT, ADDRESS_PROOF, INCOME_PROOF, EMPLOYMENT_PROOF
                .fileName(file.getOriginalFilename())
                .encryptedPath(encryptedPath)
                .contentType(file.getContentType())
                .fileHash(originalFileHash)
                .uploadedAt(LocalDateTime.now())
                .build();

        // Update customer document list (replace if already exists)
        customer.getUploadedDocuments().removeIf(d -> d.getDocumentType().equals(documentType));
        customer.getUploadedDocuments().add(doc);

        // Change KYC Status to Pending verification
        customer.setKycStatus(KycStatus.PENDING);
        customerRepository.save(customer);

        auditLogService.log(userId, customer.getFullName(), "DOCUMENT_UPLOAD", 
                "Uploaded encrypted document: " + documentType + ", file hash: " + originalFileHash, "127.0.0.1");

        notificationService.sendInApp(userId, "Document Uploaded Successfully", 
                "Your " + documentType + " has been uploaded and encrypted. KYC Status is now PENDING issuer verification.");
        
        // In-app notification to all issuers
        userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.ROLE_ISSUER)
                .forEach(issuer -> notificationService.sendInApp(issuer.getId(), "New KYC Verification Required", 
                        "Customer " + customer.getFullName() + " has uploaded a new document for verification."));

        return customer;
    }

    public List<Credential> getWalletCredentials(String customerId) {
        return credentialRepository.findByCustomerIdAndStatus(customerId, "ACTIVE");
    }

    public List<Consent> getConsents(String customerId) {
        return consentRepository.findByCustomerId(customerId);
    }

    public Consent handleConsent(String userId, String consentId, String action) {
        Customer customer = getCustomerByUserId(userId);
        Consent consent = consentRepository.findById(consentId)
                .orElseThrow(() -> new IllegalArgumentException("Consent request not found: " + consentId));

        if (!consent.getCustomerId().equals(customer.getId())) {
            throw new SecurityException("Unauthorized access to consent request");
        }

        consent.setUpdatedAt(LocalDateTime.now());

        if ("APPROVE".equalsIgnoreCase(action)) {
            consent.setStatus("APPROVED");
            consent.setExpirationDate(LocalDateTime.now().plusDays(30).withNano(0)); // Valid for 30 days with zero nanoseconds

            // Cryptographic consent hash: SHA-256 of metadata
            String consentString = consent.getId() + "|" + customer.getId() + "|APPROVED|" + consent.getExpirationDate();
            String consentHash = sha256(consentString);

            // Write to local blockchain simulation
            String txId = blockchainService.writeConsent(consent.getId(), consentHash, customer.getId());
            consent.setBlockchainTxId(txId);

            auditLogService.log(userId, customer.getFullName(), "CONSENT_GRANTED", 
                    "Approved consent for " + consent.getRequestorName() + " to access credentials: " + consent.getRequestedCredentials() + ". TxHash: " + txId, "127.0.0.1");

            notificationService.sendInApp(userId, "Consent Granted", 
                    "You have granted access to " + consent.getRequestorName() + ". A consent record was written to the blockchain ledger.");
            
            notificationService.sendInApp(consent.getRequestorId(), "Consent Request Approved", 
                    "Customer " + customer.getFullName() + " has approved your consent request for product application.");

        } else if ("REJECT".equalsIgnoreCase(action)) {
            consent.setStatus("REJECTED");
            auditLogService.log(userId, customer.getFullName(), "CONSENT_REJECTED", 
                    "Rejected consent request from " + consent.getRequestorName(), "127.0.0.1");

            notificationService.sendInApp(userId, "Consent Request Rejected", 
                    "You rejected the consent request from " + consent.getRequestorName());
            
            notificationService.sendInApp(consent.getRequestorId(), "Consent Request Rejected", 
                    "Customer " + customer.getFullName() + " has rejected your consent request.");

        } else if ("REVOKE".equalsIgnoreCase(action)) {
            consent.setStatus("REVOKED");
            
            // Revocation blockchain log
            String consentString = consent.getId() + "|" + customer.getId() + "|REVOKED|" + LocalDateTime.now();
            String consentHash = sha256(consentString);
            String txId = blockchainService.writeConsent(consent.getId(), consentHash, customer.getId());
            consent.setBlockchainTxId(txId);

            auditLogService.log(userId, customer.getFullName(), "CONSENT_REVOKED", 
                    "Revoked consent access for " + consent.getRequestorName() + ". Revocation TxHash: " + txId, "127.0.0.1");

            notificationService.sendInApp(userId, "Consent Revoked", 
                    "You have revoked consent access for " + consent.getRequestorName() + ". Revocation details stored on blockchain.");
            
            notificationService.sendInApp(consent.getRequestorId(), "Consent Access Revoked", 
                    "Customer " + customer.getFullName() + " has revoked your consent access.");
        }

        return consentRepository.save(consent);
    }

    private String sha256(String base) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(base.getBytes("UTF-8"));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
