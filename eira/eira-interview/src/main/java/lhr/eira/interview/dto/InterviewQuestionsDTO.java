package lhr.eira.interview.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 面试题列表DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InterviewQuestionsDTO {

    /**
     * 候选人ID
     */
    private Long candidateId;

    /**
     * 候选人姓名
     */
    private String candidateName;

    /**
     * 职位名称
     */
    private String position;

    /**
     * 生成的问题列表
     */
    private List<InterviewQuestionDTO> questions;

    /**
     * 总体建议
     */
    private String suggestion;
}
