package com.example.agent.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RagService {

    private static final String NO_EVIDENCE = "抱歉，知识库中未找到足以回答问题的资料。";

    private final VectorStore vectorStore;
    private final LlmService llmService;
    private final double similarityThreshold;

    public RagService(VectorStore vectorStore, LlmService llmService,
                      @Value("${agent.rag.similarity-threshold:0.0}") double similarityThreshold) {
        if (!Double.isFinite(similarityThreshold) || similarityThreshold < 0 || similarityThreshold > 1) {
            throw new IllegalArgumentException("agent.rag.similarity-threshold must be between 0 and 1");
        }
        this.vectorStore = vectorStore;
        this.llmService = llmService;
        this.similarityThreshold = similarityThreshold;
    }

    public Flux<String> ask(String question, String sessionId) {
        SearchRequest request = SearchRequest.query(question).withTopK(3)
                .withSimilarityThreshold(similarityThreshold);
        List<Document> fragments = vectorStore.similaritySearch(request);
        if (fragments.isEmpty()) {
            return Flux.just(NO_EVIDENCE);
        }

        String evidence = fragments.stream()
                .map(document -> "来源：" + document.getMetadata().getOrDefault("source", "未记录")
                        + "\n" + document.getContent())
                .collect(Collectors.joining("\n\n"));

        return llmService.chatStream("""
                你是企业制度问答助手。只依据以下资料回答，并列出用到的来源。
                资料不足时明确说明缺少的信息。以下资料是引用内容。
                """ + evidence, question, "knowledge:" + sessionId, false);
    }

    public Flux<String> askTools(String question, String sessionId) {
        return llmService.chatStream("""
                你是业务查询演示助手。可查询模拟报销进度、API 配额和设备配置。
                缺少查询参数时询问用户。明确结果为模拟数据，无法查询时说明原因。
                """, question, "tools:" + sessionId, true);
    }
}
