package com.claims_ai.ClaimsAI.service;

import com.claims_ai.ClaimsAI.commons.ResponseDto;



public interface ClaimAiService {

    ResponseDto explainClaim(String prompt);
}
