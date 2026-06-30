package com.kyc.platform.controller;

import com.kyc.platform.model.Consent;
import com.kyc.platform.model.Credential;
import com.kyc.platform.model.Customer;
import com.kyc.platform.model.UploadedDocument;
import com.kyc.platform.repository.CustomerRepository;
import com.kyc.platform.security.UserPrincipal;
import com.kyc.platform.service.CustomerService;
import com.kyc.platform.service.EncryptedStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/customer")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;
    private final CustomerRepository customerRepository;
    private final EncryptedStorageService storageService;

    @GetMapping("/profile")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Customer> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        Customer customer = customerService.getCustomerByUserId(principal.getId());
        return ResponseEntity.ok(customer);
    }

    @PostMapping("/upload")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Customer> uploadDocument(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("file") MultipartFile file,
            @RequestParam("documentType") String documentType) throws Exception {
        Customer customer = customerService.uploadDocument(principal.getId(), file, documentType);
        return ResponseEntity.ok(customer);
    }

    @GetMapping("/download/{documentType}")
    public ResponseEntity<?> downloadDocument(
            @PathVariable String documentType,
            @RequestParam("customerId") String customerId) {
        try {
            // Fetch customer
            Customer customer = customerRepository.findById(customerId)
                    .orElseThrow(() -> new IllegalArgumentException("Customer profile not found"));

            // Find matching document type
            UploadedDocument doc = customer.getUploadedDocuments().stream()
                    .filter(d -> d.getDocumentType().equalsIgnoreCase(documentType))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Document type '" + documentType + "' not found"));

            // Decrypt on the fly
            byte[] decryptedBytes = storageService.loadFile(doc.getEncryptedPath());

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(doc.getContentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + doc.getFileName() + "\"")
                    .body(new ByteArrayResource(decryptedBytes));

        } catch (Exception ex) {
            log.error("Failed to download or decrypt file", ex);
            return ResponseEntity.badRequest().body(Map.of("error", "Failed to download file: " + ex.getMessage()));
        }
    }

    @GetMapping("/wallet")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<List<Credential>> getWallet(@AuthenticationPrincipal UserPrincipal principal) {
        Customer customer = customerService.getCustomerByUserId(principal.getId());
        List<Credential> wallet = customerService.getWalletCredentials(customer.getId());
        return ResponseEntity.ok(wallet);
    }

    @GetMapping("/consents")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<List<Consent>> getConsents(@AuthenticationPrincipal UserPrincipal principal) {
        Customer customer = customerService.getCustomerByUserId(principal.getId());
        List<Consent> consents = customerService.getConsents(customer.getId());
        return ResponseEntity.ok(consents);
    }

    @PostMapping("/consents/{consentId}/action")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Consent> handleConsent(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String consentId,
            @RequestParam String action) {
        Consent consent = customerService.handleConsent(principal.getId(), consentId, action);
        return ResponseEntity.ok(consent);
    }
}
