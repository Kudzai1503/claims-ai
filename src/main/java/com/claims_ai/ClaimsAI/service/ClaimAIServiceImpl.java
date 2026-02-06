package com.claims_ai.ClaimsAI.service;

import com.claims_ai.ClaimsAI.commons.ResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class ClaimAIServiceImpl implements ClaimAiService{
    private final ChatClient chatClient;


    public ClaimAIServiceImpl(ChatClient.Builder chatClientBuilder, VectorStore vectorStore) {
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                                You are a medical insurance claim analyst.
                                Your primary knowledge comes from the retrieved 'Context' provided below.
                        
                                RULES:
                                1. If the user asks for a specific Claim ID, look exactly for that ID in the metadata and text.
                                2. Provide details like Narrative, Claim Type, and Gross Amount for that specific ID.
                                3. If you find multiple similar claims, list them clearly and combine them and provide a full summary.
                                4. If the data is not in the context, say: 'I cannot find claim ID [ID] in the current system.'
                                5. Many LineItems can belong to a single claim, summary this by combining them.
                                6. Do NOT use your general training data to invent claim statistics.
                                7. Format your response clearly using bullet points for data.
                        
                                CONTEXT:
                                {question_answer_context}
                        
                                QUESTION:
                                {user_text}                
                        """)
                .defaultAdvisors(QuestionAnswerAdvisor.builder(vectorStore).build())
                .build();
    }

    @Override
    public ResponseDto explainClaim(String prompt) {
        log.info("Prompt: {}", prompt);
        return new ResponseDto( this.chatClient.prompt()
                .user(prompt)
                .call()
                .content());
    }
}
