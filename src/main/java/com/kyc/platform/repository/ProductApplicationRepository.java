package com.kyc.platform.repository;

import com.kyc.platform.model.ProductApplication;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface ProductApplicationRepository extends MongoRepository<ProductApplication, String> {
    List<ProductApplication> findByCustomerId(String customerId);
    List<ProductApplication> findByStatus(String status);
}
