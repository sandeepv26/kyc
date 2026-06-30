package com.kyc.platform.controller;

import com.kyc.platform.model.LoanRequest;
import com.kyc.platform.model.ProductApplication;
import com.kyc.platform.security.UserPrincipal;
import com.kyc.platform.service.BankService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bank")
@RequiredArgsConstructor
public class BankController {

    private final BankService bankService;

    @PostMapping("/apply")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ProductApplication> apply(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> payload) throws Exception {
        
        String productType = (String) payload.get("productType");
        double loanAmount = payload.containsKey("loanAmount") ? Double.parseDouble(payload.get("loanAmount").toString()) : 0.0;
        int tenureMonths = payload.containsKey("tenureMonths") ? Integer.parseInt(payload.get("tenureMonths").toString()) : 0;

        ProductApplication app = bankService.applyForProduct(principal.getId(), productType, loanAmount, tenureMonths);
        return ResponseEntity.ok(app);
    }

    @GetMapping("/applications")
    @PreAuthorize("hasRole('BANK_OFFICER') or hasRole('ADMIN')")
    public ResponseEntity<List<ProductApplication>> getAllApplications() {
        List<ProductApplication> apps = bankService.getAllApplications();
        return ResponseEntity.ok(apps);
    }

    @GetMapping("/my-applications")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<List<ProductApplication>> getMyApplications(@AuthenticationPrincipal UserPrincipal principal) {
        List<ProductApplication> apps = bankService.getCustomerApplications(principal.getId());
        return ResponseEntity.ok(apps);
    }

    @GetMapping("/my-loans")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<List<LoanRequest>> getMyLoans(@AuthenticationPrincipal UserPrincipal principal) {
        List<LoanRequest> loans = bankService.getCustomerLoans(principal.getId());
        return ResponseEntity.ok(loans);
    }

    @GetMapping("/applications/{applicationId}/loan")
    public ResponseEntity<LoanRequest> getLoanDetails(@PathVariable String applicationId) {
        LoanRequest loan = bankService.getLoanDetailsByApplicationId(applicationId);
        return ResponseEntity.ok(loan);
    }

    @PostMapping("/applications/{applicationId}/process")
    @PreAuthorize("hasRole('BANK_OFFICER') or hasRole('ADMIN')")
    public ResponseEntity<ProductApplication> processApplication(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String applicationId,
            @RequestParam String decision) throws Exception {
        
        ProductApplication app = bankService.processApplication(principal.getId(), applicationId, decision);
        return ResponseEntity.ok(app);
    }
}
