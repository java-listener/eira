package lhr.eira.knowledge.service;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.community.store.embedding.redis.RedisEmbeddingStore;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * RAG 查询服务
 * 功能：基于向量检索的问答
 */
@Service
public class RagQueryService {

    private static final Logger log = LoggerFactory.getLogger(RagQueryService.class);

    private final EmbeddingModel embeddingModel;
    private final RedisEmbeddingStore embeddingStore;
    private final ChatModel chatLanguageModel;

    private static final int DEFAULT_TOP_K = 5;
    private static final double MIN_SCORE = 0.5;

    public RagQueryService(EmbeddingModel embeddingModel,
                          RedisEmbeddingStore embeddingStore,
                          ChatModel chatLanguageModel) {
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        this.chatLanguageModel = chatLanguageModel;
    }

    /**
     * RAG 问答
     */
    public String query(String question) {
        log.info("RAG查询: {}", question);

        // 1. 检索相关文档片段
        List<TextSegment> relevantDocs = retrieve(question);

        if (relevantDocs.isEmpty()) {
            // 没有检索到相关文档，进行通用对话
            log.info("未检索到相关文档，转为通用对话");
            return chatLanguageModel.chat(question);
        }

        // 2. 构建 RAG prompt
        String context = buildContext(relevantDocs);
        String prompt = buildRagPrompt(question, context);

        // 3. 调用 LLM 生成答案
        String answer = chatLanguageModel.chat(prompt);

        log.info("RAG回答完成，长度: {} 字符", answer.length());
        return answer;
    }

    /**
     * RAG 问答 - 返回完整回答
     */
    public String queryFull(String question) throws Exception {
        log.info("RAG查询: {}", question);

        // 1. 检索相关文档片段
        List<TextSegment> relevantDocs = retrieve(question);

        if (relevantDocs.isEmpty()) {
            log.info("未检索到相关文档，转为通用对话");
            return chatLanguageModel.chat(question);
        }

        // 2. 构建 RAG prompt
        String context = buildContext(relevantDocs);
        String prompt = buildRagPrompt(question, context);

        // 3. 调用 LLM 生成答案
        String answer = chatLanguageModel.chat(prompt);

        log.info("RAG回答完成，长度: {} 字符", answer.length());
        return answer;
    }

    /**
     * 向量检索
     */
    public List<TextSegment> retrieve(String query) {
        return retrieve(query, DEFAULT_TOP_K);
    }

    /**
     * 向量检索（指定返回数量）
     */
    public List<TextSegment> retrieve(String query, int topK) {
        try {
            // 将查询文本向量化
            Embedding queryEmbedding = embeddingModel.embed(query).content();

            // 构建搜索请求
            EmbeddingSearchRequest searchRequest = EmbeddingSearchRequest.builder()
                    .queryEmbedding(queryEmbedding)
                    .maxResults(topK)
                    .minScore(MIN_SCORE)
                    .build();

            // 执行搜索
            EmbeddingSearchResult<TextSegment> result = embeddingStore.search(searchRequest);

            // 提取结果
            List<TextSegment> segments = new ArrayList<>();
            for (var match : result.matches()) {
                TextSegment segment = match.embedded();
                if (segment != null && segment.text() != null) {
                    segments.add(segment);
                }
            }

            log.info("检索完成，找到 {} 条相关文档", segments.size());
            return segments;

        } catch (Exception e) {
            log.error("检索失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 存储文档到向量库
     */
    public void addDocument(String text, String metadata) {
        try {
            // 将文本包装为 Segment（包含元数据）
            dev.langchain4j.data.document.Metadata meta = new dev.langchain4j.data.document.Metadata();
            meta.put("source", metadata);
            TextSegment segment = TextSegment.from(text, meta);

            // 生成向量
            Embedding embedding = embeddingModel.embed(segment).content();

            // 同时存储向量和文本
            embeddingStore.add(embedding, segment);

            log.info("文档已存入向量库，元数据: {}", metadata);
        } catch (Exception e) {
            log.error("文档存储失败", e);
            throw new RuntimeException("文档存储失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建上下文
     */
    private String buildContext(List<TextSegment> segments) {
        StringBuilder sb = new StringBuilder();
        sb.append("以下是与问题相关的文档内容：\n\n");

        for (int i = 0; i < segments.size(); i++) {
            TextSegment segment = segments.get(i);
            sb.append("--- 文档 ").append(i + 1).append(" ---\n");
            sb.append(segment.text()).append("\n\n");
        }

        return sb.toString();
    }

    /**
     * 构建 RAG Prompt
     */
    private String buildRagPrompt(String question, String context) {
        return String.format("""
                你是一个专业的企业知识助手。请根据以下上下文内容回答用户的问题。

                要求：
                1. 如果上下文中包含相关信息，请基于上下文进行回答
                2. 如果上下文中没有相关信息，请说明"我没有找到相关的信息"
                3. 回答要准确、简洁、有条理

                %s

                用户问题：%s

                回答：
                """, context, question);
    }
}
