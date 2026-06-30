package com.kyc.platform.repository;

import com.kyc.platform.model.Issuer;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.Optional;
import java.util.List;

public interface IssuerRepository extends MongoRepository<Issuer, String> {
    Optional<Issuer> findByUserId(String userId);
    List<Issuer> findByIsApproved(boolean isApproved);
}
