package lhr.eira.common.dto.interview;

import lombok.Data;

/**
 * 单个面试题 DTO
 */
@Data
public class InterviewQuestionDTO {
    /** 题目序号 */
    private Integer index;

    /** 题目类型 */
    private String type;

    /** 题目内容 */
    private String question;

    /** 考察要点 */
    private String keyPoint;

    /** 参考答案（可选） */
    private String referenceAnswer;

    /** 难度等级：EASY / MEDIUM / HARD */
    private String difficulty;
}
