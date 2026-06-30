package com.kyc.platform.controller;

import com.kyc.platform.model.AuditLog;
import com.kyc.platform.security.UserPrincipal;
import com.kyc.platform.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @PreAuthorize("hasRole('BANK_OFFICER') or hasRole('ADMIN')")
    public ResponseEntity<List<AuditLog>> getAllLogs() {
        return ResponseEntity.ok(auditLogService.getAllLogs());
    }

    @GetMapping("/my")
    public ResponseEntity<List<AuditLog>> getMyLogs(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(auditLogService.getUserLogs(principal.getId()));
    }
}
