package com.example.agent.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class LlmService {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;

    public LlmService(ChatClient.Builder chatClientBuilder, ChatMemory chatMemory) {
        this.chatClient = chatClientBuilder.build();
        this.chatMemory = chatMemory;
    }

    public Flux<String> chatStream(String systemText, String userText, String sessionId, boolean enableTools) {
        var request = chatClient.prompt()
                .system(systemText)
                .user(userText)
                .advisors(new MessageChatMemoryAdvisor(chatMemory, sessionId, 10));
        if (enableTools) {
            request.functions("queryExpenseStatus", "queryCustomerApiTier", "queryITEquipmentStatus");
        }
        return request.stream().content();
    }
}
