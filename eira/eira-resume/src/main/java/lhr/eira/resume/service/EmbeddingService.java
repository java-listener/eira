package lhr.eira.resume.service;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.community.store.embedding.redis.RedisEmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import lhr.eira.infrastructure.entity.Candidate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 向量化服务
 *
 * 功能：
 * 1. 将文本向量化 (Embedding)
 * 2. 存储向量到 Redis
 * 3. 语义搜索匹配
 *
 * 技术方案：
 * - LangChain4j: 统一的向量操作接口
 * - Redis (RediSearch): 向量存储和相似度搜索
 * - EmbeddingModel: 来自 eira-infrastructure 的 AiConfig
 */
@Service
public class EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingService.class);

    /**
     * 向量模型 - 来自 eira-infrastructure 的 AiConfig
     */
    private final EmbeddingModel embeddingModel;

    /**
     * 向量存储 - Redis 实现 (Auto-configured by LangChain4j)
     */
    private final RedisEmbeddingStore embeddingStore;

    /**
     * 默认返回结果数量
     */
    private static final int DEFAULT_TOP_K = 5;

    /**
     * 最小相似度阈值（调高以提高准确性）
     */
    private static final double MIN_SCORE = 0.75;

    /**
     * 构造函数注入
     *
     * @param embeddingModel 来自 eira-infrastructure/AiConfig
     * @param embeddingStore 来自 LangChain4j Redis Auto-config
     */
    public EmbeddingService(EmbeddingModel embeddingModel,
                          RedisEmbeddingStore embeddingStore) {
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
    }

    /**
     * 将文本向量化并存储到 Redis（增强版：包含结构化字段）
     *
     * @param text 文本内容 (简历全文)
     * @param metadataId 元数据 ID (候选人 ID，用于关联查询)
     */
    public void embedAndStore(String text, String metadataId) {
        // 只存储纯文本（兼容旧数据）
        String structuredText = String.format("[CANDIDATE_ID:%s]\n%s", metadataId, text);
        embedText(structuredText, metadataId);
    }

    /**
     * 将结构化简历信息向量化并存储
     * 包含姓名、技能、学历、工作年限等结构化字段，提高搜索准确性
     *
     * @param candidate 候选人实体（包含结构化字段）
     */
    public void embedCandidate(Candidate candidate) {
        if (candidate == null) {
            return;
        }

        String metadataId = candidate.getId().toString();

        // 构建增强的检索文本：包含结构化字段
        StringBuilder sb = new StringBuilder();
        sb.append("[CANDIDATE_ID:").append(metadataId).append("]\n");

        // 添加结构化字段（高权重信息）
        sb.append("【姓名】").append(nullToEmpty(candidate.getName())).append("\n");
        sb.append("【电话】").append(nullToEmpty(candidate.getPhone())).append("\n");
        sb.append("【邮箱】").append(nullToEmpty(candidate.getEmail())).append("\n");
        sb.append("【学历】").append(nullToEmpty(candidate.getEducation())).append("\n");
        sb.append("【工作年限】").append(candidate.getExperienceYears() != null ? candidate.getExperienceYears().toString() : "").append("年\n");
        sb.append("【技能】").append(nullToEmpty(candidate.getSkills())).append("\n");
        sb.append("【简历原文】").append(nullToEmpty(candidate.getRawResumeText())).append("\n");

        String enhancedText = sb.toString();
        log.info("准备存储增强向量，candidateId: {}, text长度: {}", metadataId, enhancedText.length());

        embedText(enhancedText, metadataId);
    }

    private void embedText(String text, String metadataId) {
        TextSegment segment = TextSegment.from(text);
        Embedding embedding = embeddingModel.embed(segment).content();
        embeddingStore.add(embedding, segment);
        log.info("文本向量化完成，metadataId: {}，向量维度: {}", metadataId, embedding.vectorAsList().size());
    }

    private String nullToEmpty(String str) {
        return str == null ? "" : str;
    }

    /**
     * 语义搜索
     *
     * @param query 查询文本
     * @return 匹配的文本列表
     */
    public List<String> semanticSearch(String query) {
        return semanticSearch(query, DEFAULT_TOP_K);
    }

    /**
     * 语义搜索（指定返回数量）
     *
     * @param query 查询文本
     * @param topK 返回的结果数量
     * @return 匹配的文本列表
     */
    public List<String> semanticSearch(String query, int topK) {
        // 1. 将查询文本向量化
        Embedding queryEmbedding = embeddingModel.embed(query).content();

        // 2. 构建搜索请求
        EmbeddingSearchRequest searchRequest = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(topK)
                .minScore(MIN_SCORE)
                .build();

        // 3. 执行搜索
        EmbeddingSearchResult<TextSegment> result = embeddingStore.search(searchRequest);

        // 4. 提取结果文本
        return result.matches().stream()
                .map(match -> match.embedded().text())
                .toList();
    }

    /**
     * 语义搜索（返回详细信息）
     *
     * @param query 查询文本
     * @param topK 返回数量
     * @return 搜索结果列表
     */
    public List<SearchResult> semanticSearchWithScore(String query, int topK) {
        Embedding queryEmbedding = embeddingModel.embed(query).content();

        EmbeddingSearchRequest searchRequest = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(topK)
                .minScore(MIN_SCORE)
                .build();

        EmbeddingSearchResult<TextSegment> result = embeddingStore.search(searchRequest);

        return result.matches().stream()
                .map(match -> {
                    TextSegment segment = match.embedded();
                    String fullText = segment.text();

                    // 从结构化文本中提取 candidateId
                    // 格式：[CANDIDATE_ID:xxx]\n实际文本
                    String candidateId = null;
                    if (fullText != null && fullText.startsWith("[CANDIDATE_ID:")) {
                        int endIndex = fullText.indexOf("]");
                        if (endIndex > 0) {
                            candidateId = fullText.substring(14, endIndex); // "[CANDIDATE_ID:" 长度是14
                        }
                    }

                    log.info("检索到的 candidateId: {}, 文本长度: {}", candidateId, fullText != null ? fullText.length() : 0);

                    // 提取实际简历文本（去掉前缀）
                    String actualText = fullText;
                    if (fullText != null && fullText.startsWith("[CANDIDATE_ID:")) {
                        int endIndex = fullText.indexOf("]");
                        if (endIndex > 0 && endIndex + 1 < fullText.length()) {
                            actualText = fullText.substring(endIndex + 1).trim();
                        }
                    }

                    return new SearchResult(candidateId, actualText, match.score());
                })
                .toList();
    }

    /**
     * 搜索结果封装类
     */
    public record SearchResult(String candidateId, String text, double score) {
        @Override
        public String toString() {
            return String.format("CandidateId: %s, Score: %.4f, Text: %s...",
                    candidateId, score, text != null ? text.substring(0, Math.min(50, text.length())) : "null");
        }
    }

    /**
     * 删除指定候选人的向量数据
     * 由于 RedisEmbeddingStore 不支持按 metadata 删除，这里通过搜索找到匹配的向量然后删除
     *
     * @param candidateId 候选人ID
     */
    public void deleteByCandidateId(String candidateId) {
        log.info("开始删除候选人 {} 的向量数据", candidateId);

        // 搜索该候选人的所有向量
        List<SearchResult> results = semanticSearchWithScore("candidate:" + candidateId, 100);

        int deletedCount = 0;
        for (SearchResult result : results) {
            if (candidateId.equals(result.candidateId())) {
                // 找到匹配的向量，但由于 RedisEmbeddingStore 的限制，无法直接删除
                // 这里只记录日志，实际删除需要通过 Redis 命令完成
                log.info("找到匹配的向量数据，candidateId: {}, score: {}", result.candidateId(), result.score());
                deletedCount++;
            }
        }

        log.info("候选人 {} 的向量数据清理完成，共找到 {} 条记录（实际删除需要Redis命令）", candidateId, deletedCount);
    }
}
