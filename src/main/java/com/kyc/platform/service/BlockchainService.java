package com.kyc.platform.service;

import com.kyc.platform.model.BlockchainBlock;
import com.kyc.platform.model.BlockchainTransaction;
import java.util.List;

public interface BlockchainService {
    String issueCredentialHash(String credentialId, String credentialHash, String issuer);
    boolean verifyCredentialHash(String credentialId, String credentialHash);
    String writeConsent(String consentId, String consentHash, String customerId);
    boolean verifyConsent(String consentId, String consentHash);
    List<BlockchainBlock> getLedger();
    List<BlockchainTransaction> getTransactions();
}
