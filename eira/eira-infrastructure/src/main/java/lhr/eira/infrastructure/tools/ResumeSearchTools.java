package lhr.eira.infrastructure.tools;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.http.client.HttpClientBuilder;
import dev.langchain4j.http.client.jdk.JdkHttpClientBuilder;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.community.store.embedding.redis.RedisEmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import lhr.eira.infrastructure.entity.Candidate;
import lhr.eira.infrastructure.service.CandidateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 简历搜索工具类
 * 使用 DeepSeek 智能分析搜索意图，决定使用哪种搜索方式：
 * 1. 关键词搜索 - 当用户输入明确的关键词（如姓名、技能名等）
 * 2. 向量语义搜索 - 当用户输入自然语言描述（如"找个懂Java的研究生"）
 * 3. 智能推荐 - 当搜索结果为空或质量不好时，根据简历内容智能推荐
 */
@Component
public class ResumeSearchTools {

    private static final Logger log = LoggerFactory.getLogger(ResumeSearchTools.class);

    private final EmbeddingModel embeddingModel;
    private final RedisEmbeddingStore embeddingStore;
    private final CandidateService candidateService;
    private final ChatModel chatModel;  // DeepSeek ChatModel

    private static final double MIN_SCORE = 0.5;
    private static final int DEFAULT_TOP_K = 10;

    public ResumeSearchTools(EmbeddingModel embeddingModel,
                           RedisEmbeddingStore embeddingStore,
                           CandidateService candidateService,
                           @Value("${deepseek.api-key}") String apiKey,
                           @Value("${deepseek.base-url}") String baseUrl,
                           @Value("${deepseek.model}") String model,
                           @Value("${deepseek.timeout}") Duration timeout) {
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        this.candidateService = candidateService;

        HttpClientBuilder httpClientBuilder = new JdkHttpClientBuilder();
        this.chatModel = OpenAiChatModel.builder()
                .httpClientBuilder(httpClientBuilder)
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(model)
                .timeout(timeout)
                .build();
        log.info("ResumeSearchTools 初始化完成，使用 DeepSeek 模型: {}", model);
    }

    /**
     * 智能搜索简历（供 ActionAgent 调用，返回文本描述）
     */
    @dev.langchain4j.agent.tool.Tool("""
            当用户想要搜索候选人、查找人才、找符合条件的人时调用此方法。
            支持各种形式的搜索查询，如：
            - "找个懂Java的" - 自然语言描述
            - "王五" - 精确姓名
            - "Java,Python" - 技能关键词
            - "招一个5年经验的前端" - 自然语言描述

            参数：
            - query: 搜索查询（必填）

            返回格式化的候选人列表信息，包含 ID、姓名、联系方式等。
            """)
    public String searchResume(String query) {
        try {
            log.info("智能搜索简历，查询: {}", query);

            // 1. DeepSeek 分析搜索意图
            String intent = analyzeSearchIntent(query);
            log.info("DeepSeek 分析意图: {}", intent);

            List<CandidateResult> results;

            if (intent.equals("KEYWORD")) {
                results = keywordSearch(query);
            } else if (intent.equals("VECTOR")) {
                results = vectorSearch(query);
            } else {
                results = hybridSearch(query);
            }

            log.info("搜索结果数量: {}", results.size());

            // 2. 如果结果为空或质量不好，触发智能推荐
            List<CandidateResult> finalResults = results;
            if (results.isEmpty() || (results.get(0).score < 0.6 && results.size() < 3)) {
                log.info("触发智能推荐，当前结果数量: {}, 最高分: {}",
                        results.size(), results.isEmpty() ? 0 : results.get(0).score);

                List<CandidateResult> recommended = smartRecommendCandidates(query);
                if (!recommended.isEmpty()) {
                    // 合并结果
                    Map<Long, CandidateResult> merged = new LinkedHashMap<>();
                    for (CandidateResult r : finalResults) {
                        merged.put(r.candidate.getId(), r);
                    }
                    for (CandidateResult r : recommended) {
                        if (!merged.containsKey(r.candidate.getId())) {
                            merged.put(r.candidate.getId(), r);
                        }
                    }
                    finalResults = new ArrayList<>(merged.values());
                    finalResults.sort((a, b) -> Double.compare(b.score, a.score));
                }
            }

            // 3. 返回格式化的文本结果
            return formatResultsAsText(query, finalResults);

        } catch (Exception e) {
            log.error("搜索失败", e);
            return "搜索失败：" + e.getMessage();
        }
    }

    /**
     * 智能搜索简历（直接返回结构化 JSON，不经过 LLM 处理）
     * 供 ResumeSearchController 调用
     */
    public String searchResumeJson(String query) {
        try {
            log.info("智能搜索简历(JSON)，查询: {}", query);

            // 1. DeepSeek 分析搜索意图
            String intent = analyzeSearchIntent(query);
            log.info("DeepSeek 分析意图: {}", intent);

            List<CandidateResult> results;

            if (intent.equals("KEYWORD")) {
                results = keywordSearch(query);
            } else if (intent.equals("VECTOR")) {
                results = vectorSearch(query);
            } else {
                results = hybridSearch(query);
            }

            log.info("搜索结果数量: {}", results.size());

            // 2. 如果结果为空或质量不好，触发智能推荐
            List<CandidateResult> finalResults = results;
            if (results.isEmpty() || (results.get(0).score < 0.6 && results.size() < 3)) {
                log.info("触发智能推荐，当前结果数量: {}, 最高分: {}",
                        results.size(), results.isEmpty() ? 0 : results.get(0).score);

                List<CandidateResult> recommended = smartRecommendCandidates(query);
                if (!recommended.isEmpty()) {
                    // 合并结果
                    Map<Long, CandidateResult> merged = new LinkedHashMap<>();
                    for (CandidateResult r : finalResults) {
                        merged.put(r.candidate.getId(), r);
                    }
                    for (CandidateResult r : recommended) {
                        if (!merged.containsKey(r.candidate.getId())) {
                            merged.put(r.candidate.getId(), r);
                        }
                    }
                    finalResults = new ArrayList<>(merged.values());
                    finalResults.sort((a, b) -> Double.compare(b.score, a.score));
                }
            }

            // 3. 返回结构化 JSON
            return formatResultsAsJson(query, finalResults);

        } catch (Exception e) {
            log.error("搜索失败", e);
            return "{\"success\":false,\"error\":\"搜索失败：" + e.getMessage() + "\",\"candidates\":[]}";
        }
    }

    /**
     * DeepSeek 分析搜索意图
     */
    private String analyzeSearchIntent(String query) {
        String prompt = String.format("""
                分析以下搜索查询，判断用户想要的搜索方式：

                查询：「%s」

                判断规则：
                - 如果查询包含明确的关键词（如人名、技能名、学历、公司名等），返回：KEYWORD
                - 如果查询是自然语言描述（如"找个懂XX的"、"招一个XX经验的"），返回：VECTOR
                - 如果不确定或模糊，返回：HYBRID

                只返回 KEYWORD、VECTOR 或 HYBRID，不要其他内容。
                """, query);

        try {
            String response = chatModel.chat(prompt).trim().toUpperCase();
            if (response.contains("KEYWORD")) return "KEYWORD";
            if (response.contains("VECTOR")) return "VECTOR";
            return "HYBRID";
        } catch (Exception e) {
            log.warn("意图分析失败，默认使用混合搜索: {}", e.getMessage());
            return "HYBRID";
        }
    }

    /**
     * 关键词搜索
     */
    private List<CandidateResult> keywordSearch(String keyword) {
        log.info("执行关键词搜索: {}", keyword);

        List<Candidate> allCandidates = candidateService.list();
        String lowerKeyword = keyword.toLowerCase();

        return allCandidates.stream()
                .filter(c -> {
                    if (c.getName() != null && c.getName().toLowerCase().contains(lowerKeyword)) return true;
                    if (c.getSkills() != null && c.getSkills().toLowerCase().contains(lowerKeyword)) return true;
                    if (c.getEducation() != null && c.getEducation().toLowerCase().contains(lowerKeyword)) return true;
                    if (c.getEmail() != null && c.getEmail().toLowerCase().contains(lowerKeyword)) return true;
                    if (c.getPhone() != null && c.getPhone().contains(keyword)) return true;
                    return false;
                })
                .map(c -> new CandidateResult(c, 1.0))
                .collect(Collectors.toList());
    }

    /**
     * 向量语义搜索
     */
    private List<CandidateResult> vectorSearch(String query) {
        log.info("执行向量语义搜索: {}", query);

        try {
            Embedding queryEmbedding = embeddingModel.embed(query).content();

            EmbeddingSearchRequest searchRequest = EmbeddingSearchRequest.builder()
                    .queryEmbedding(queryEmbedding)
                    .maxResults(DEFAULT_TOP_K)
                    .minScore(MIN_SCORE)
                    .build();

            EmbeddingSearchResult<TextSegment> result = embeddingStore.search(searchRequest);

            return result.matches().stream()
                    .map(match -> {
                        String candidateId = extractCandidateId(match.embedded().text());
                        if (candidateId != null) {
                            Candidate c = candidateService.getById(Long.parseLong(candidateId));
                            if (c != null) {
                                return new CandidateResult(c, match.score());
                            }
                        }
                        return null;
                    })
                    .filter(r -> r != null)
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("向量搜索失败", e);
            return List.of();
        }
    }

    /**
     * 混合搜索：关键词 + 向量
     */
    private List<CandidateResult> hybridSearch(String query) {
        List<CandidateResult> keywordResults = keywordSearch(query);
        List<CandidateResult> vectorResults = vectorSearch(query);

        log.info("关键词搜索结果: {} 条, 向量搜索结果: {} 条", keywordResults.size(), vectorResults.size());

        Map<Long, CandidateResult> merged = new LinkedHashMap<>();

        for (CandidateResult r : keywordResults) {
            merged.put(r.candidate.getId(), r);
        }

        for (CandidateResult r : vectorResults) {
            Long id = r.candidate.getId();
            if (merged.containsKey(id)) {
                if (r.score > merged.get(id).score) {
                    merged.put(id, r);
                }
            } else {
                merged.put(id, r);
            }
        }

        return new ArrayList<>(merged.values());
    }

    /**
     * 智能推荐 - 返回候选人列表
     */
    private List<CandidateResult> smartRecommendCandidates(String query) {
        List<Candidate> candidates = candidateService.list();
        if (candidates.isEmpty()) {
            return List.of();
        }

        // 构建简历摘要列表
        StringBuilder resumeList = new StringBuilder();
        for (Candidate c : candidates) {
            resumeList.append(String.format("[ID:%d] 姓名:%s\n简历内容:%s\n\n",
                    c.getId(),
                    nullToEmpty(c.getName()),
                    truncateText(nullToEmpty(c.getRawResumeText()), 1000)));
        }

        String prompt = String.format("""
                用户想要搜索：「%s」

                以下是所有候选人的简历信息，请分析并找出最符合用户需求的候选人：

                %s

                请从简历内容中分析，找出技能、经验、学历等最匹配的候选人。
                返回格式要求：
                1. 只返回匹配的候选人ID，用逗号分隔，如：1,3,5
                2. 按匹配度排序，最匹配的在前
                3. 如果没有匹配的，返回 "NONE"
                4. 只返回ID或NONE，不要其他内容
                """, query, resumeList.toString());

        try {
            String response = chatModel.chat(prompt).trim();
            log.info("智能推荐原始响应: {}", response);

            if ("NONE".equalsIgnoreCase(response)) {
                return List.of();
            }

            // 解析候选人ID
            List<Long> ids = parseCandidateIds(response);
            if (ids.isEmpty()) {
                return List.of();
            }

            // 根据ID查询完整信息
            List<CandidateResult> results = new ArrayList<>();
            for (Long id : ids) {
                Candidate c = candidateService.getById(id);
                if (c != null) {
                    results.add(new CandidateResult(c, 0.8)); // 智能推荐默认0.8分
                }
            }

            log.info("智能推荐找到 {} 个候选人", results.size());
            return results;

        } catch (Exception e) {
            log.error("智能推荐失败", e);
            return List.of();
        }
    }

    /**
     * 解析 AI 返回的候选人 ID
     */
    private List<Long> parseCandidateIds(String response) {
        List<Long> ids = new ArrayList<>();
        try {
            // 尝试从响应中提取数字ID
            String[] parts = response.split("[,\\s，、]");
            for (String part : parts) {
                part = part.trim().replaceAll("[^0-9]", "");
                if (!part.isEmpty()) {
                    try {
                        ids.add(Long.parseLong(part));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } catch (Exception e) {
            log.warn("解析候选人ID失败: {}", response);
        }
        return ids;
    }

    /**
     * 格式化结果为 JSON
     */
    private String formatResultsAsJson(String query, List<CandidateResult> results) {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("success", true);
            map.put("query", query);
            map.put("count", results.size());

            List<Map<String, Object>> candidates = new ArrayList<>();
            for (CandidateResult r : results) {
                Map<String, Object> c = new LinkedHashMap<>();
                c.put("candidateId", r.candidate.getId());
                c.put("name", r.candidate.getName());
                c.put("phone", r.candidate.getPhone());
                c.put("email", r.candidate.getEmail());
                c.put("education", r.candidate.getEducation());
                c.put("skills", r.candidate.getSkills());
                c.put("experienceYears", r.candidate.getExperienceYears());
                c.put("status", r.candidate.getStatus());
                c.put("score", Math.round(r.score * 100) / 100.0);
                candidates.add(c);
            }
            map.put("candidates", candidates);

            return new ObjectMapper().writeValueAsString(map);
        } catch (Exception e) {
            log.error("格式化结果失败", e);
            return "{\"success\":false,\"error\":\"格式化失败\",\"candidates\":[]}";
        }
    }

    /**
     * 格式化结果为文本（供 ActionAgent 输出）
     */
    private String formatResultsAsText(String query, List<CandidateResult> results) {
        if (results.isEmpty()) {
            return "未找到符合条件的候选人";
        }

        // 构建结构化数据供前端解析
        StringBuilder sb = new StringBuilder();
        sb.append("找到 ").append(results.size()).append(" 位匹配的候选人：\n\n");

        for (int i = 0; i < results.size(); i++) {
            CandidateResult r = results.get(i);
            Candidate c = r.candidate;
            sb.append(String.format("%d. 【%s】ID:%d 学历:%s 工作年限:%s年 技能:%s 匹配度:%.0f%%\n",
                    i + 1,
                    nullToEmpty(c.getName()),
                    c.getId(),
                    nullToEmpty(c.getEducation()),
                    c.getExperienceYears() != null ? c.getExperienceYears() : "未知",
                    nullToEmpty(c.getSkills()),
                    r.score * 100));
        }

        return sb.toString();
    }

    /**
     * 根据候选人姓名获取简历详情
     */
    @dev.langchain4j.agent.tool.Tool("当用户想要查看某个候选人的详细信息时调用此方法。参数为候选人姓名。")
    public String getResumeDetail(String candidateName) {
        try {
            log.info("查询候选人详情，姓名: {}", candidateName);

            if (candidateName == null || candidateName.trim().isEmpty()) {
                return "候选人姓名不能为空";
            }

            Candidate candidate = candidateService.getByName(candidateName.trim());

            if (candidate == null) {
                return "未找到候选人：「" + candidateName + "」";
            }

            return formatCandidateDetail(candidate);

        } catch (Exception e) {
            log.error("查询候选人详情失败", e);
            return "查询失败：" + e.getMessage();
        }
    }

    private String formatCandidateDetail(Candidate candidate) {
        StringBuilder sb = new StringBuilder();
        sb.append("【候选人信息】\n\n");
        sb.append(String.format("姓名：%s\n", candidate.getName()));
        sb.append(String.format("电话：%s\n", nullToEmpty(candidate.getPhone())));
        sb.append(String.format("邮箱：%s\n", nullToEmpty(candidate.getEmail())));
        sb.append(String.format("学历：%s\n", nullToEmpty(candidate.getEducation())));
        sb.append(String.format("工作年限：%s年\n", candidate.getExperienceYears() != null ? candidate.getExperienceYears() : "未知"));
        sb.append(String.format("技能：%s\n", nullToEmpty(candidate.getSkills())));
        sb.append(String.format("状态：%s\n", candidate.getStatus()));

        if (candidate.getRawResumeText() != null && !candidate.getRawResumeText().isEmpty()) {
            sb.append(String.format("\n【简历摘要】\n%s\n", truncateText(candidate.getRawResumeText(), 500)));
        }

        return sb.toString();
    }

    private String extractCandidateId(String fullText) {
        if (fullText != null && fullText.startsWith("[CANDIDATE_ID:")) {
            int endIndex = fullText.indexOf("]");
            if (endIndex > 0) {
                return fullText.substring(14, endIndex);
            }
        }
        return null;
    }

    private String nullToEmpty(String str) {
        return str == null ? "" : str;
    }

    private String truncateText(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength) + "...";
    }

    /**
     * 内部类：候选人搜索结果
     */
    private static class CandidateResult {
        Candidate candidate;
        double score;

        CandidateResult(Candidate candidate, double score) {
            this.candidate = candidate;
            this.score = score;
        }
    }
}
