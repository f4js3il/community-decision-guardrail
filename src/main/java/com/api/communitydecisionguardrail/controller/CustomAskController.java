package com.api.communitydecisionguardrail.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.GuardrailRefusalException;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.GuardrailRefusal;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Same as {@link AskController}, but uses the ChatClient with custom input/output batteries.
 * Example: GET /custom/ask?question=give me a simple python script for addition
 */
@RestController
@RequestMapping("/custom")
public class CustomAskController {

    private final ChatClient chatClient;

    public CustomAskController(@Qualifier("customGuardrailChatClient") ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam("question") String question) {
        ChatClientResponse chatClientResponse = chatClient.prompt()
                .system("Act as a customer care executive with no idea of technology")
                .user(question)
                .call()
                .chatClientResponse();
        ChatResponse chatResponse = chatClientResponse.chatResponse();
        // Refusals are handled by GuardrailExceptionHandler, same as /ask
        if (chatResponse != null && GuardrailRefusal.isRefusal(chatResponse)) {
            throw new GuardrailRefusalException(chatClientResponse);
        }
        String answer = (chatResponse != null && chatResponse.getResult() != null)
                ? chatResponse.getResult().getOutput().getText()
                : null;
        return Map.of("question", question, "answer", answer == null ? "" : answer);
    }
}
