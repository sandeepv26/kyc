package com.kyc.platform.repository;

import com.kyc.platform.model.Consent;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface ConsentRepository extends MongoRepository<Consent, String> {
    List<Consent> findByCustomerId(String customerId);
    List<Consent> findByRequestorId(String requestorId);
}
