package com.kyc.platform.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.platform.model.*;
import com.kyc.platform.repository.CredentialRepository;
import com.kyc.platform.repository.CustomerRepository;
import com.kyc.platform.repository.IssuerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class IssuerService {

    private final CustomerRepository customerRepository;
    private final IssuerRepository issuerRepository;
    private final CredentialRepository credentialRepository;
    private final BlockchainService blockchainService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    private static final String ISSUER_PRIVATE_KEY_SEED = "KyC_PlAtFoRm_IsSuEr_PrIvAtE_KeY_SeEd_#2026!";

    public List<Customer> getPendingCustomers() {
        // Fetch all customers that have PENDING KYC status
        return customerRepository.findAll().stream()
                .filter(c -> c.getKycStatus() == KycStatus.PENDING || c.getKycStatus() == KycStatus.NOT_STARTED)
                .toList();
    }

    public Issuer getIssuerByUserId(String userId) {
        return issuerRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Issuer profile not found for user: " + userId));
    }

    public Credential issueCredential(String issuerUserId, String customerId, String credentialType, Map<String, String> claims) throws Exception {
        Issuer issuer = getIssuerByUserId(issuerUserId);
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + customerId));

        // Create Verifiable Credential template
        Credential credential = Credential.builder()
                .id(UUID.randomUUID().toString())
                .customerId(customer.getId())
                .issuerId(issuer.getId())
                .issuerName(issuer.getName())
                .credentialType(credentialType) // IDENTITY, INCOME, ADDRESS, EMPLOYMENT
                .claims(claims)
                .status("ACTIVE")
                .issuanceDate(LocalDateTime.now())
                .expirationDate(LocalDateTime.now().plusYears(1)) // Valid for 1 year
                .build();

        // 1. Generate digital signature (Simulated ECDSA using HMAC SHA-256 from claims + Private Seed)
        String claimsJson = objectMapper.writeValueAsString(claims);
        String signaturePayload = credentialType + "|" + customer.getId() + "|" + claimsJson + "|" + ISSUER_PRIVATE_KEY_SEED + "|" + issuer.getId();
        String signature = sha256(signaturePayload);
        credential.setSignature(signature);

        // 2. Compute the complete Credential Hash (SHA-256 of claims + signature)
        String credentialPayload = claimsJson + "|" + signature;
        String credentialHash = sha256(credentialPayload);
        credential.setCredentialHash(credentialHash);

        // 3. Write Credential Hash to Blockchain Ledger
        String txId = blockchainService.issueCredentialHash(credential.getId() != null ? credential.getId() : UUID.randomUUID().toString(), credentialHash, issuer.getName());
        credential.setBlockchainTxId(txId);

        // 4. Save to wallet database
        Credential savedCredential = credentialRepository.save(credential);

        auditLogService.log(issuerUserId, issuer.getName(), "CREDENTIAL_ISSUED", 
                "Issued Verifiable Credential: " + credentialType + " to Customer: " + customer.getFullName() + ". Blockchain TxId: " + txId, "127.0.0.1");

        notificationService.sendInApp(customer.getUserId(), "New Verifiable Credential Received", 
                "A new " + credentialType + " Verifiable Credential has been issued by " + issuer.getName() + " and pushed to your wallet!");

        return savedCredential;
    }

    public Customer approveCustomerKyc(String issuerUserId, String customerId) {
        Issuer issuer = getIssuerByUserId(issuerUserId);
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + customerId));

        customer.setKycStatus(KycStatus.VERIFIED);
        Customer updatedCustomer = customerRepository.save(customer);

        auditLogService.log(issuerUserId, issuer.getName(), "KYC_APPROVED", 
                "Approved KYC onboarding for Customer: " + customer.getFullName(), "127.0.0.1");

        notificationService.sendInApp(customer.getUserId(), "KYC Onboarding Approved", 
                "Congratulations! Your KYC documents have been verified and approved. You can now securely apply for banking products.");

        return updatedCustomer;
    }

    public Customer rejectCustomerKyc(String issuerUserId, String customerId, String reason) {
        Issuer issuer = getIssuerByUserId(issuerUserId);
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + customerId));

        customer.setKycStatus(KycStatus.REJECTED);
        Customer updatedCustomer = customerRepository.save(customer);

        auditLogService.log(issuerUserId, issuer.getName(), "KYC_REJECTED", 
                "Rejected KYC onboarding for Customer: " + customer.getFullName() + ". Reason: " + reason, "127.0.0.1");

        notificationService.sendInApp(customer.getUserId(), "KYC Onboarding Rejected", 
                "Your KYC documents were rejected by the verifier. Reason: " + reason + ". Please re-upload correct documents.");

        return updatedCustomer;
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
