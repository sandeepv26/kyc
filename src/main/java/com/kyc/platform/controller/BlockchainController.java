package com.kyc.platform.controller;

import com.kyc.platform.model.BlockchainBlock;
import com.kyc.platform.model.BlockchainTransaction;
import com.kyc.platform.service.BlockchainService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/blockchain")
@RequiredArgsConstructor
public class BlockchainController {

    private final BlockchainService blockchainService;

    @GetMapping("/ledger")
    public ResponseEntity<List<BlockchainBlock>> getLedger() {
        return ResponseEntity.ok(blockchainService.getLedger());
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<BlockchainTransaction>> getTransactions() {
        return ResponseEntity.ok(blockchainService.getTransactions());
    }

    @GetMapping("/verify")
    public ResponseEntity<?> verifyHash(
            @RequestParam String type, // CREDENTIAL or CONSENT
            @RequestParam String id,
            @RequestParam String hash) {
        
        boolean isVerified = false;
        if ("CREDENTIAL".equalsIgnoreCase(type)) {
            isVerified = blockchainService.verifyCredentialHash(id, hash);
        } else if ("CONSENT".equalsIgnoreCase(type)) {
            isVerified = blockchainService.verifyConsent(id, hash);
        } else {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid verification type. Use 'CREDENTIAL' or 'CONSENT'."));
        }

        return ResponseEntity.ok(Map.of(
                "type", type,
                "id", id,
                "hash", hash,
                "verified", isVerified,
                "message", isVerified ? "Cryptographic hash match found on-chain." : "No matching hash record found on the ledger. Block may be altered or not written yet."
        ));
    }
}
