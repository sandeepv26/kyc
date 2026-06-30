package com.kyc.platform.controller;

import com.kyc.platform.model.Credential;
import com.kyc.platform.model.Customer;
import com.kyc.platform.model.Issuer;
import com.kyc.platform.security.UserPrincipal;
import com.kyc.platform.service.IssuerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/issuer")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ISSUER') or hasRole('ADMIN')")
public class IssuerController {

    private final IssuerService issuerService;

    @GetMapping("/profile")
    public ResponseEntity<Issuer> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        Issuer issuer = issuerService.getIssuerByUserId(principal.getId());
        return ResponseEntity.ok(issuer);
    }

    @GetMapping("/customers/pending")
    public ResponseEntity<List<Customer>> getPendingCustomers() {
        List<Customer> pending = issuerService.getPendingCustomers();
        return ResponseEntity.ok(pending);
    }

    @PostMapping("/customers/{customerId}/approve")
    public ResponseEntity<Customer> approveCustomer(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String customerId) {
        Customer customer = issuerService.approveCustomerKyc(principal.getId(), customerId);
        return ResponseEntity.ok(customer);
    }

    @PostMapping("/customers/{customerId}/reject")
    public ResponseEntity<Customer> rejectCustomer(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String customerId,
            @RequestParam String reason) {
        Customer customer = issuerService.rejectCustomerKyc(principal.getId(), customerId, reason);
        return ResponseEntity.ok(customer);
    }

    @PostMapping("/credentials/issue")
    public ResponseEntity<Credential> issueCredential(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> payload) throws Exception {
        
        String customerId = (String) payload.get("customerId");
        String credentialType = (String) payload.get("credentialType");
        @SuppressWarnings("unchecked")
        Map<String, String> claims = (Map<String, String>) payload.get("claims");

        Credential credential = issuerService.issueCredential(principal.getId(), customerId, credentialType, claims);
        return ResponseEntity.ok(credential);
    }
}
