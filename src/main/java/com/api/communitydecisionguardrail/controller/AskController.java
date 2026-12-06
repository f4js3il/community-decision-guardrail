package com.api.communitydecisionguardrail.controller;


import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.GuardrailRefusalException;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.GuardrailRefusal;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AskController {

    private final ChatClient chatClient;

    public AskController(@Qualifier("chatClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    /**
     * Ask a question through the guarded ChatClient.
     * A blocked prompt or answer comes back as the guardrail's refusal text instead of a model answer.
     * Example: GET /ask?question=How tall is Mount Everest?
     */
    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam("question") String question) {
        ChatClientResponse chatClientResponse = chatClient.prompt().system("Act as a customer care executive with no idea of technology").user(question).call().chatClientResponse();
        ChatResponse chatResponse = chatClientResponse.chatResponse();
        // A guardrail refusal is a normal response, not an exception: turn it into one here.
        // Spring AI's GuardrailRefusalException carries the whole response, so the advice can read the outcome.
        if (GuardrailRefusal.isRefusal(chatResponse)) {
            throw new GuardrailRefusalException(chatClientResponse);
        }
        String answer = (chatResponse != null && chatResponse.getResult() != null)
                ? chatResponse.getResult().getOutput().getText()
                : null;
        return Map.of("question", question, "answer", answer == null ? "" : answer);
    }
}
