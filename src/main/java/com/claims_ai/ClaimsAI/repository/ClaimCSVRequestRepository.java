package com.claims_ai.ClaimsAI.repository;

import com.claims_ai.ClaimsAI.service.ClaimCSVRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClaimCSVRequestRepository extends JpaRepository<ClaimCSVRequest, Long> {
}