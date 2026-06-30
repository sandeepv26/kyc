package com.kyc.platform.repository;

import com.kyc.platform.model.Credential;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface CredentialRepository extends MongoRepository<Credential, String> {
    List<Credential> findByCustomerId(String customerId);
    List<Credential> findByCustomerIdAndStatus(String customerId, String status);
    Optional<Credential> findByCustomerIdAndCredentialTypeAndStatus(String customerId, String credentialType, String status);
}
