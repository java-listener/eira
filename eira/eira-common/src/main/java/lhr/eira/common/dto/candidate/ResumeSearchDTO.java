package lhr.eira.common.dto.candidate;

import lombok.Data;

/**
 * 简历搜索结果 DTO
 */
@Data
public class ResumeSearchDTO {
    /** 候选人ID */
    private Long candidateId;

    /** 姓名 */
    private String name;

    /** 技能 */
    private String skills;

    /** 工作年限 */
    private Integer experienceYears;

    /** 学历 */
    private String education;

    /** 匹配度分数（0-100） */
    private Double score;

    /** AI推荐理由 */
    private String reason;

    /** 原始简历文本（用于Copilot查看） */
    private String rawResumeText;

    /** 状态 */
    private String status;
}
