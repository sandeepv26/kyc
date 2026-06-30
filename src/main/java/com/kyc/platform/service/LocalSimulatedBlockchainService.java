package com.kyc.platform.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kyc.platform.model.BlockchainBlock;
import com.kyc.platform.model.BlockchainTransaction;
import com.kyc.platform.repository.BlockchainTransactionRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LocalSimulatedBlockchainService implements BlockchainService {

    private final BlockchainTransactionRepository transactionRepository;
    private final ObjectMapper objectMapper;

    @Value("${kyc.storage.dir}")
    private String storageDir;

    private List<BlockchainBlock> blockchain = new ArrayList<>();
    private final String DIFFICULTY_TARGET = "00"; // Simulates simple Proof of Work

    @PostConstruct
    public void init() {
        // Ensure storage directory exists
        File dir = new File(storageDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        File ledgerFile = new File(storageDir, "blockchain_ledger.json");
        if (ledgerFile.exists()) {
            try {
                blockchain = objectMapper.readValue(ledgerFile, new TypeReference<List<BlockchainBlock>>() {});
                log.info("Loaded blockchain ledger containing {} blocks", blockchain.size());
            } catch (IOException e) {
                log.error("Failed to load blockchain ledger. Initializing new chain.", e);
                initializeNewChain();
            }
        } else {
            initializeNewChain();
        }
    }

    private synchronized void initializeNewChain() {
        blockchain.clear();
        log.info("Creating Genesis Block...");
        BlockchainBlock genesis = mineBlock("GENESIS_BLOCK: Reusable KYC Consent Ledger Genesis", "0", 0);
        blockchain.add(genesis);
        saveLedgerToFile();
    }

    private synchronized void saveLedgerToFile() {
        File ledgerFile = new File(storageDir, "blockchain_ledger.json");
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(ledgerFile, blockchain);
        } catch (IOException e) {
            log.error("Failed to save ledger to file", e);
        }
    }

    private String calculateHash(int index, long timestamp, String previousHash, String data, long nonce) {
        try {
            String input = index + timestamp + previousHash + data + nonce;
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes("UTF-8"));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private BlockchainBlock mineBlock(String data, String previousHash, int index) {
        long timestamp = System.currentTimeMillis();
        long nonce = 0;
        String hash = calculateHash(index, timestamp, previousHash, data, nonce);
        while (!hash.startsWith(DIFFICULTY_TARGET)) {
            nonce++;
            hash = calculateHash(index, timestamp, previousHash, data, nonce);
        }
        return new BlockchainBlock(index, timestamp, previousHash, data, hash, nonce);
    }

    private synchronized BlockchainBlock addBlock(String data) {
        BlockchainBlock lastBlock = blockchain.get(blockchain.size() - 1);
        BlockchainBlock newBlock = mineBlock(data, lastBlock.getHash(), blockchain.size());
        blockchain.add(newBlock);
        saveLedgerToFile();
        return newBlock;
    }

    @Override
    public synchronized String issueCredentialHash(String credentialId, String credentialHash, String issuer) {
        String dataPayload = "CREDENTIAL_HASH: credentialId=" + credentialId + ", hash=" + credentialHash;
        BlockchainBlock block = addBlock(dataPayload);

        String txId = "tx_" + UUID.randomUUID().toString().replace("-", "");

        BlockchainTransaction transaction = BlockchainTransaction.builder()
                .txId(txId)
                .blockNumber(block.getIndex())
                .type("CREDENTIAL_HASH")
                .hashValue(credentialHash)
                .issuer(issuer)
                .details(dataPayload)
                .timestamp(LocalDateTime.now())
                .build();

        transactionRepository.save(transaction);
        log.info("Issued Credential Hash onto blockchain block {}. TxId: {}", block.getIndex(), txId);
        return txId;
    }

    @Override
    public boolean verifyCredentialHash(String credentialId, String credentialHash) {
        // Query blockchain transactions
        return transactionRepository.findByHashValue(credentialHash)
                .map(tx -> tx.getDetails().contains("credentialId=" + credentialId))
                .orElse(false);
    }

    @Override
    public synchronized String writeConsent(String consentId, String consentHash, String customerId) {
        String dataPayload = "CONSENT_HASH: consentId=" + consentId + ", hash=" + consentHash;
        BlockchainBlock block = addBlock(dataPayload);

        String txId = "tx_" + UUID.randomUUID().toString().replace("-", "");

        BlockchainTransaction transaction = BlockchainTransaction.builder()
                .txId(txId)
                .blockNumber(block.getIndex())
                .type("CONSENT_HASH")
                .hashValue(consentHash)
                .issuer(customerId)
                .details(dataPayload)
                .timestamp(LocalDateTime.now())
                .build();

        transactionRepository.save(transaction);
        log.info("Wrote Consent Hash onto blockchain block {}. TxId: {}", block.getIndex(), txId);
        return txId;
    }

    @Override
    public boolean verifyConsent(String consentId, String consentHash) {
        return transactionRepository.findByHashValue(consentHash)
                .map(tx -> tx.getDetails().contains("consentId=" + consentId))
                .orElse(false);
    }

    @Override
    public List<BlockchainBlock> getLedger() {
        return new ArrayList<>(blockchain);
    }

    @Override
    public List<BlockchainTransaction> getTransactions() {
        return transactionRepository.findAllByOrderByTimestampDesc();
    }
}
