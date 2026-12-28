package com.example.agent.controller;

import com.example.agent.service.RagService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@CrossOrigin
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final RagService ragService;

    public ChatController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping(value = "/ask-knowledge", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> askKnowledge(@RequestParam String question,
                                     @RequestParam(defaultValue = "default-session") String sessionId) {
        return ragService.ask(question, sessionId);
    }

    @PostMapping(value = "/ask-tools", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> askTools(@RequestParam String question, @RequestParam String sessionId) {
        return ragService.askTools(question, sessionId);
    }
}
