package com.claims_ai.ClaimsAI.controller;



import com.claims_ai.ClaimsAI.service.ClaimAiService;
import com.claims_ai.ClaimsAI.service.ClaimIngestionService;
import com.claims_ai.ClaimsAI.commons.ResponseDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimIngestionService ingestionService;
    private final ClaimAiService aiService;

    @Autowired
    public ClaimController(ClaimIngestionService ingestionService, ClaimAiService aiService) {
        this.ingestionService = ingestionService;
        this.aiService = aiService;
    }

    @PostMapping(value = "upload/csv", consumes = "multipart/form-data")
    public ResponseEntity<ResponseDto> uploadClaims(@RequestParam MultipartFile file) throws Exception {
        try {
            ingestionService.ingestCsv(file);
            return ResponseEntity.ok(new ResponseDto("CSV file uploaded successfully"));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(new ResponseDto("Error: " + e.getMessage()));
        }
    }

    @GetMapping("/explain")
    public ResponseEntity<ResponseDto> explain(@RequestParam(value = "question", defaultValue = "Summarize the claims in the system.") String question) {
        try {
            var response = aiService.explainClaim(question);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(new ResponseDto("Error: " + e.getMessage()));
        }
    }
}
