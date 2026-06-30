package com.kyc.platform.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.platform.model.*;
import com.kyc.platform.repository.ConsentRepository;
import com.kyc.platform.repository.CredentialRepository;
import com.kyc.platform.repository.CustomerRepository;
import com.kyc.platform.repository.LoanRequestRepository;
import com.kyc.platform.repository.ProductApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BankService {

    private final ProductApplicationRepository applicationRepository;
    private final LoanRequestRepository loanRequestRepository;
    private final CustomerRepository customerRepository;
    private final ConsentRepository consentRepository;
    private final CredentialRepository credentialRepository;
    private final BlockchainService blockchainService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    private static final String ISSUER_PRIVATE_KEY_SEED = "KyC_PlAtFoRm_IsSuEr_PrIvAtE_KeY_SeEd_#2026!";

    @Transactional
    public ProductApplication applyForProduct(String customerUserId, String productType, double loanAmount, int tenureMonths) throws Exception {
        Customer customer = customerRepository.findByUserId(customerUserId)
                .orElseThrow(() -> new IllegalArgumentException("Customer profile not found for user: " + customerUserId));

        if (customer.getKycStatus() != KycStatus.VERIFIED) {
            throw new IllegalStateException("Your KYC onboarding status is not VERIFIED. Current status: " + customer.getKycStatus());
        }

        // Determine required credentials based on product type
        List<String> requiredCreds = switch (productType.toUpperCase()) {
            case "SAVINGS_ACCOUNT" -> List.of("IDENTITY");
            case "CREDED_CARD" -> List.of("IDENTITY", "INCOME");
            case "CREDIT_CARD" -> List.of("IDENTITY", "INCOME");
            case "MORTGAGE" -> List.of("IDENTITY", "INCOME", "ADDRESS", "EMPLOYMENT");
            case "LOAN" -> List.of("IDENTITY", "INCOME", "ADDRESS");
            default -> List.of("IDENTITY");
        };

        // 1. Create Consent Request
        Consent consent = Consent.builder()
                .customerId(customer.getId())
                .requestorId("BANK_OFFICER_SYSTEM")
                .requestorName("Acme Central Bank")
                .requestedCredentials(requiredCreds)
                .status("PENDING")
                .purpose(productType + " Application Verification")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        consentRepository.save(consent);

        // 2. Create Product Application
        ProductApplication app = ProductApplication.builder()
                .customerId(customer.getId())
                .customerName(customer.getFullName())
                .productType(productType)
                .status("PENDING")
                .requiredCredentials(requiredCreds)
                .consentId(consent.getId())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        applicationRepository.save(app);

        // 3. Create specific Loan Request if applicable
        if (productType.equalsIgnoreCase("LOAN") || productType.equalsIgnoreCase("MORTGAGE")) {
            LoanRequest loan = LoanRequest.builder()
                    .applicationId(app.getId())
                    .customerId(customer.getId())
                    .amount(loanAmount)
                    .tenureMonths(tenureMonths)
                    .interestRate(productType.equalsIgnoreCase("MORTGAGE") ? 4.5 : 7.2)
                    .status("PENDING")
                    .createdAt(LocalDateTime.now())
                    .build();
            loanRequestRepository.save(loan);
        }

        // 4. Send customer notification alerts (Simulated SMS/Email/In-App)
        notificationService.sendInApp(customer.getUserId(), "Consent Request Generated", 
                "Acme Central Bank has requested access to your credentials [" + String.join(", ", requiredCreds) + "] for a " + productType + " application. Please review and grant consent.");
        notificationService.sendEmail(customer.getUserId(), "Action Required: Consent Requested by Acme Central Bank", 
                "Dear " + customer.getFullName() + ", please log into your KYC Platform wallet to approve or decline the consent request.");
        notificationService.sendSms(customer.getUserId(), "KYC platform", "Acme Bank requests consent to verify your credentials. Approve at: http://localhost:5173/consents");

        auditLogService.log(customer.getUserId(), customer.getFullName(), "PRODUCT_APPLICATION_CREATED", 
                "Applied for product: " + productType + ", generated consent ID: " + consent.getId(), "127.0.0.1");

        return app;
    }

    public List<ProductApplication> getAllApplications() {
        return applicationRepository.findAll();
    }

    public List<ProductApplication> getCustomerApplications(String customerUserId) {
        Customer customer = customerRepository.findByUserId(customerUserId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found"));
        return applicationRepository.findByCustomerId(customer.getId());
    }

    public List<LoanRequest> getCustomerLoans(String customerUserId) {
        Customer customer = customerRepository.findByUserId(customerUserId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found"));
        return loanRequestRepository.findByCustomerId(customer.getId());
    }

    public LoanRequest getLoanDetailsByApplicationId(String applicationId) {
        return loanRequestRepository.findByApplicationId(applicationId).orElse(null);
    }

    @Transactional
    public ProductApplication processApplication(String officerUserId, String applicationId, String decision) throws Exception {
        ProductApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + applicationId));

        Consent consent = consentRepository.findById(app.getConsentId())
                .orElseThrow(() -> new IllegalArgumentException("Linked consent request not found"));

        if (!"APPROVED".equalsIgnoreCase(consent.getStatus())) {
            throw new IllegalStateException("Cannot process application. Customer consent has status: " + consent.getStatus());
        }

        if (consent.getExpirationDate().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("Customer consent has expired. Please request a new consent.");
        }

        Customer customer = customerRepository.findById(app.getCustomerId())
                .orElseThrow(() -> new IllegalArgumentException("Customer profile not found"));

        if ("APPROVE".equalsIgnoreCase(decision)) {
            // Perform Cryptographic Audits on shared credentials!
            List<Credential> customerCredentials = credentialRepository.findByCustomerId(customer.getId());
            
            for (String requiredType : app.getRequiredCredentials()) {
                final String reqType = requiredType;
                Credential credential = customerCredentials.stream()
                        .filter(c -> {
                            String cType = c.getCredentialType();
                            return (cType.equalsIgnoreCase(reqType) || 
                                    cType.equalsIgnoreCase(reqType + "_CREDENTIAL") || 
                                    reqType.equalsIgnoreCase(cType + "_CREDENTIAL")) 
                                    && "ACTIVE".equalsIgnoreCase(c.getStatus());
                        })
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("Required active credential '" + requiredType + "' was not found in customer's wallet."));

                // 1. Verify Issuer's Digital Signature
                String claimsJson = objectMapper.writeValueAsString(credential.getClaims());
                String signaturePayload = credential.getCredentialType() + "|" + customer.getId() + "|" + claimsJson + "|" + ISSUER_PRIVATE_KEY_SEED + "|" + credential.getIssuerId();
                String expectedSignature = sha256(signaturePayload);

                if (!expectedSignature.equals(credential.getSignature())) {
                    throw new SecurityException("Cryptographic verification FAILED: Verifiable Credential signature is INVALID for type " + requiredType);
                }

                // 2. Verify Credential Hash exists on Blockchain Ledger
                String credentialPayload = claimsJson + "|" + credential.getSignature();
                String credentialHash = sha256(credentialPayload);

                boolean existsOnBlockchain = blockchainService.verifyCredentialHash(credential.getId(), credentialHash);
                if (!existsOnBlockchain) {
                    throw new SecurityException("Cryptographic verification FAILED: Credential hash not found or altered on Blockchain for type " + requiredType);
                }
            }

            // 3. Verify Customer's Consent Hash exists on Blockchain Ledger
            String consentString = consent.getId() + "|" + customer.getId() + "|APPROVED|" + consent.getExpirationDate();
            String consentHash = sha256(consentString);

            boolean consentOnBlockchain = blockchainService.verifyConsent(consent.getId(), consentHash);
            if (!consentOnBlockchain) {
                throw new SecurityException("Cryptographic verification FAILED: Consent record hash was not verified on Blockchain.");
            }

            // If we reached here, ALL CRYPTOGRAPHIC CHECKS ARE SUCCESSFUL!
            app.setStatus("APPROVED");
            app.setUpdatedAt(LocalDateTime.now());
            applicationRepository.save(app);

            // Update associated loan if applicable
            loanRequestRepository.findByApplicationId(applicationId).ifPresent(loan -> {
                loan.setStatus("APPROVED");
                loanRequestRepository.save(loan);
            });

            auditLogService.log(officerUserId, "BANK_OFFICER", "APPLICATION_APPROVED", 
                    "Cryptographically verified all credentials & consent. APPROVED application ID: " + applicationId, "127.0.0.1");

            notificationService.sendInApp(customer.getUserId(), "Product Application Approved", 
                    "Your application for " + app.getProductType() + " has been approved! All credentials and consent were cryptographically verified on-chain.");

            notificationService.sendEmail(customer.getUserId(), "Product Approval: " + app.getProductType(), 
                    "Dear " + customer.getFullName() + ", we are pleased to inform you that your application for " + app.getProductType() + " is approved.");

        } else if ("REJECT".equalsIgnoreCase(decision)) {
            app.setStatus("REJECTED");
            app.setUpdatedAt(LocalDateTime.now());
            applicationRepository.save(app);

            loanRequestRepository.findByApplicationId(applicationId).ifPresent(loan -> {
                loan.setStatus("REJECTED");
                loanRequestRepository.save(loan);
            });

            auditLogService.log(officerUserId, "BANK_OFFICER", "APPLICATION_REJECTED", 
                    "REJECTED application ID: " + applicationId, "127.0.0.1");

            notificationService.sendInApp(customer.getUserId(), "Product Application Rejected", 
                    "Your application for " + app.getProductType() + " has been declined by the loan officer.");
        }

        return app;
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
