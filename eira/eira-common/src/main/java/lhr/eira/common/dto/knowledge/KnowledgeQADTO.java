package lhr.eira.common.dto.knowledge;

import lombok.Data;

/**
 * 知识问答 DTO
 */
@Data
public class KnowledgeQADTO {
    /** 问题 */
    private String question;

    /** 答案 */
    private String answer;

    /** 来源文档 */
    private String sourceDoc;

    /** 置信度 */
    private Double confidence;
}
