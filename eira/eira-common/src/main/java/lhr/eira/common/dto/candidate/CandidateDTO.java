package lhr.eira.common.dto.candidate;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 候选人完整信息 DTO
 */
@Data
public class CandidateDTO {
    /** 主键ID */
    private Long id;

    /** 姓名 */
    private String name;

    /** 手机号 */
    private String phone;

    /** 邮箱 */
    private String email;

    /** 核心技能（逗号分隔） */
    private String skills;

    /** 学历 */
    private String education;

    /** 工作年限 */
    private Integer experienceYears;

    /** 原始简历文本（用于RAG） */
    private String rawResumeText;

    /** 简历文件OSS路径 */
    private String resumeFilePath;

    /** AI生成的面试题（JSON格式） */
    private String resumeInterviewQuestions;

    /** AI分析的优缺点（JSON格式） */
    private String resumeAiAnalysis;

    /** 状态：NEW / INTERVIEWING / HIRED / REJECTED */
    private String status;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
