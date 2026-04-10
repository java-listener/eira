package lhr.eira.interview.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 面试题DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterviewQuestionDTO {

    /**
     * 题目编号
     */
    private Integer index;

    /**
     * 题目类型：技术/项目/行为
     */
    private String type;

    /**
     * 题目内容
     */
    private String question;

    /**
     * 考察要点
     */
    private String keyPoint;

    /**
     * 参考答案（可选）
     */
    private String answer;
}
