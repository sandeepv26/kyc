package com.kyc.platform.repository;

import com.kyc.platform.model.BlockchainTransaction;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface BlockchainTransactionRepository extends MongoRepository<BlockchainTransaction, String> {
    Optional<BlockchainTransaction> findByTxId(String txId);
    Optional<BlockchainTransaction> findByHashValue(String hashValue);
    List<BlockchainTransaction> findAllByOrderByTimestampDesc();
}
