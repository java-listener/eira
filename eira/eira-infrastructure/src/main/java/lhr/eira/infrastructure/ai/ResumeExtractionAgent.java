package lhr.eira.infrastructure.ai;

import lhr.eira.common.dto.candidate.CandidateDTO;

/**
 * 简历提取 Agent 接口
 * 使用 @Tool 让 AI 自动调用工具提取简历信息
 */
public interface ResumeExtractionAgent {

    /**
     * 提取简历结构化信息
     * AI 会自动调用 @Tool 方法来提取信息
     */
    CandidateDTO extract(String resumeText);
}
