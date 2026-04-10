package lhr.eira.infrastructure.ai;

import lhr.eira.common.dto.candidate.CandidateDTO;

/**
 * 招聘 Agent 接口
 * 使用 AiServices.builder() 构建实现，自动实现：
 * - 对话上下文管理
 * - 工具自动调用
 * - RAG 检索
 *
 * 注意：LangChain4j 1.0.1-beta6 版本中 @AiService 注解可能不可用，
 * 因此这里定义为普通接口，由 RecruitmentAgentFactory 使用 AiServices.builder() 构建
 */
public interface RecruitmentAgent {

    /**
     * 主对话接口
     * @param chatId 会话 ID，用于隔离 ChatMemory
     * @param userMessage 用户输入
     * @return AI 的回答
     */
    String chat(String chatId, String userMessage);

    /**
     * 结构化提取接口（ETL 用）
     * 给定简历文本，提取为结构化信息
     */
    CandidateDTO extractProfile(String resumeText);

    /**
     * 生成面试题
     */
    String generateInterviewQuestions(String resumeText, String jobDescription);

    /**
     * 分析候选人优缺点
     */
    String analyzeProsCons(String resumeText);
}
