package com.example.agent.service;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RagServiceTest {

    private final VectorStore vectors = mock(VectorStore.class);
    private final LlmService llm = mock(LlmService.class);
    private final RagService service = new RagService(vectors, llm, 0.6);

    @Test
    void knowledgeWithoutEvidenceReturnsFallbackWithoutCallingModel() {
        when(vectors.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        assertEquals("抱歉，知识库中未找到足以回答问题的资料。",
                service.ask("报销需要什么材料？", "a").blockFirst(Duration.ofSeconds(1)));
        verifyNoInteractions(llm);
    }

    @Test
    void knowledgeWithEvidenceSuppliesSourceAndLeavesToolsDisabled() {
        when(vectors.similaritySearch(argThat((SearchRequest request) -> request.getTopK() == 3
                && request.getSimilarityThreshold() == 0.6)))
                .thenReturn(List.of(new Document("需要发票。", Map.of("source", "报销制度.pdf"))));
        when(llm.chatStream(contains("报销制度.pdf\n需要发票。"), eq("报销材料"), eq("knowledge:a"), eq(false)))
                .thenReturn(Flux.just("需要发票。"));

        assertEquals("需要发票。", service.ask("报销材料", "a").blockFirst(Duration.ofSeconds(1)));
        verify(llm).chatStream(contains("报销制度.pdf\n需要发票。"), eq("报销材料"), eq("knowledge:a"), eq(false));
    }

    @Test
    void toolRequestBypassesVectorSearchAndUsesSeparateMemory() {
        when(llm.chatStream(contains("模拟"), eq("查一下小林的报销进度"), eq("tools:a"), eq(true)))
                .thenReturn(Flux.just("模拟结果：审批中。"));

        assertEquals("模拟结果：审批中。", service.askTools("查一下小林的报销进度", "a")
                .blockFirst(Duration.ofSeconds(1)));
        verifyNoInteractions(vectors);
    }

    @Test
    void rejectsInvalidSimilarityThreshold() {
        assertThrows(IllegalArgumentException.class, () -> new RagService(vectors, llm, 1.1));
    }
}
