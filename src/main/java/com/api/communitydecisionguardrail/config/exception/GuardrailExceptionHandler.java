package com.api.communitydecisionguardrail.config.exception;

import org.springaicommunity.decision.guardrail.DecisionGuardrailAdvisor;
import org.springaicommunity.decision.selfrefine.DecisionSelfRefineFailedException;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.GuardrailRefusalException;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GuardrailExceptionHandler {

    /**
     * Input or output guardrail refused the turn.
     * Thrown by our controller (or by ChatClient.entity(...) when using structured output).
     */
    @ExceptionHandler(GuardrailRefusalException.class)
    public ResponseEntity<Map<String, String>> guardrailRefused(GuardrailRefusalException ex) {
        ChatClientResponse response = ex.getChatClientResponse();
        // "BLOCK" or "SUPPORT" (self-harm signal -> support message instead of the plain refusal)
        Object outcome = response.context().get(DecisionGuardrailAdvisor.OUTCOME_CONTEXT_KEY);
        // Only an output refusal keeps the token usage of the answer it replaced; an input refusal never called the model.
        String stage = modelWasCalled(response.chatResponse()) ? "output" : "input";

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "error", "Guardrail refused the " + stage,
                "stage", stage,
                "outcome", String.valueOf(outcome),
                "message", String.valueOf(ex.getRefusal())));
    }

    /** The judge still failed the answer after all self-refine retries (failOnExhaustedAttempts = true). */
    @ExceptionHandler(DecisionSelfRefineFailedException.class)
    public ResponseEntity<Map<String, String>> refineFailed(DecisionSelfRefineFailedException ex) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(Map.of(
                "error", "Answer failed quality checks after retries",
                "summary", String.valueOf(ex.verdict().summary()),
                "feedback", String.valueOf(ex.verdict().feedback())));
    }

    private static boolean modelWasCalled(ChatResponse chatResponse) {
        if (chatResponse == null) {
            return false;
        }
        Usage usage = chatResponse.getMetadata().getUsage();
        return usage.getTotalTokens() > 0;
    }
}
