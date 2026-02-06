package com.claims_ai.ClaimsAI.service;

import com.claims_ai.ClaimsAI.repository.ClaimCSVRequestRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.opencsv.bean.CsvToBeanBuilder;
import com.opencsv.bean.HeaderColumnNameTranslateMappingStrategy;

import java.io.BufferedReader;
import java.io.InputStreamReader;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class ClaimIngestionServiceImpl implements ClaimIngestionService {

    private final VectorStore vectorStore;

    private final ClaimCSVRequestRepository claimCSVRequestRepository;
    private static final int BATCH_SIZE = 10;
    public ClaimIngestionServiceImpl(VectorStore vectorStore, ClaimCSVRequestRepository claimCSVRequestRepository) {
        this.vectorStore = vectorStore;
        this.claimCSVRequestRepository = claimCSVRequestRepository;
    }

    @Override
    public void ingestCsv(MultipartFile file) throws Exception {
        if (file == null) throw new IllegalArgumentException("CSV file is required");

        var strategy = getClaimCSVRequestHeaderColumnNameTranslateMappingStrategy();

        try (var reader = new BufferedReader(new InputStreamReader(file.getInputStream()))) {
            List<ClaimCSVRequest> claims = new CsvToBeanBuilder<ClaimCSVRequest>(reader)
                    .withType(ClaimCSVRequest.class)
                    .withMappingStrategy(strategy)
                    .build()
                    .parse();
            claimCSVRequestRepository.saveAll(claims);

          log.info("Ingested {} claims", claims.size());
            List<Document> documents = claims.stream()
                    .filter(claim -> claim.getNarrative() != null && !claim.getNarrative().isBlank())
                    .map(claim -> {
                String text = String.format("Narrative: %s\nClaim Type: %s\nGross Amount: %s",
                        claim.getNarrative(), claim.getClaimType(), claim.getGrossAmount());

                Map<String, Object> metadata = new HashMap<>();
                metadata.put("claimId", claim.getClaimId());
                metadata.put("policyNumber", claim.getPolicyNumber());
                metadata.put("claimType", claim.getClaimType());
                metadata.put("claimStatus", claim.getClaimStatus());
                metadata.put("netAmount", claim.getNetAmount());
                metadata.put("paidTo", claim.getPaidTo());
                return new Document(claim.getClaimId(), text, metadata);
            }).toList();
            log.info("Documents: {}", documents);
            var filteredDocs = documents.stream().
                    filter(d -> d.getFormattedContent() != null)
                    .filter(d -> !d.getFormattedContent().isBlank())
                    .toList();
            for (int i = 0; i < filteredDocs.size(); i += BATCH_SIZE) {
                int end = Math.min(i + BATCH_SIZE, filteredDocs.size());
                List<Document> batch = filteredDocs.subList(i, end);
                log.info("Ingested {} claims", batch.size());
                try {
                    log.info("Sending batch of {} to Ollama/PgVector", batch.size());
                    vectorStore.add(batch);
                } catch (IllegalArgumentException e) {
                    log.error("Batch mismatch at index {}. One of these documents caused Ollama to skip an embedding: {}", i, batch);
                    for (Document doc : batch) {
                        try { vectorStore.add(List.of(doc)); }
                        catch (Exception ex) { log.error("Failed on specific doc: {}", doc.getId()); }
                    }
                }
            }
        }


    }

    public List<ClaimCSVRequest> findAll() {
        return claimCSVRequestRepository.findAll();
    }

    private static HeaderColumnNameTranslateMappingStrategy<ClaimCSVRequest> getClaimCSVRequestHeaderColumnNameTranslateMappingStrategy() {
        Map<String, String> mapping = new HashMap<>();
        mapping.put("ClaimID", "claimId");
        mapping.put("ClaimNumber", "claimNumber");
//        mapping.put("ClaimSource", "claimSource");
        mapping.put("ClaimStatus", "claimStatus");
        mapping.put("ClaimType", "claimType");
        mapping.put("GrossAmount", "grossAmount");
        mapping.put("Narrative", "narrative");
        mapping.put("NetAmount", "netAmount");
        mapping.put("PaidTo", "paidTo");
//        mapping.put("Received Date", "receivedDate");
//        mapping.put("ClaimShortFall", "claimShortFall");
//        mapping.put("ClaimDate", "claimDate");
//        mapping.put("DOC", "dateOfCommencement");
        mapping.put("PolicyStatus", "policyStatus");
        mapping.put("Suffix", "suffix");
        mapping.put("PolicyNumber", "policyNumber");
//        mapping.put("DOB", "dateOfBirth");
//        mapping.put("DependantType", "dependantType");
        mapping.put("FirstName", "firstName");
        mapping.put("Gender", "gender");
        mapping.put("LastName", "lastName");
//        mapping.put("MaritalStatus", "maritalStatus");
//        mapping.put("Title", "title");
        mapping.put("ApprovedAmount", "approvedAmount");
        mapping.put("AwardedAmount", "awardedAmount");
        mapping.put("BenefitName", "benefitName");
        mapping.put("ClaimedAmount", "claimedAmount");
        mapping.put("Code", "code");
//        mapping.put("Condition", "condition");
//        mapping.put("Description", "description");
//        mapping.put("LineItemStatus", "lineItemStatus");
        mapping.put("Quantity", "quantity");
//        mapping.put("ShortFall", "shortFall");
//        mapping.put("Treatment Date", "treatmentDate");
        mapping.put("Modifier Description", "modifierDescription");

        var strategy = new HeaderColumnNameTranslateMappingStrategy<ClaimCSVRequest>();
        strategy.setType(ClaimCSVRequest.class);
        strategy.setColumnMapping(mapping);
        return strategy;
    }
}
