package com.kyc.platform.repository;

import com.kyc.platform.model.LoanRequest;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface LoanRequestRepository extends MongoRepository<LoanRequest, String> {
    Optional<LoanRequest> findByApplicationId(String applicationId);
    List<LoanRequest> findByCustomerId(String customerId);
}
