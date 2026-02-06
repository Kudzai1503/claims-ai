package com.claims_ai.ClaimsAI.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ClaimIngestionService {

    void ingestCsv(MultipartFile file) throws Exception;

    List<ClaimCSVRequest> findAll();
}
