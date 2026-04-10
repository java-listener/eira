package lhr.eira.common.dto.interview;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 面试题列表 DTO
 */
@Data
public class InterviewQuestionsDTO {
    /** 候选人ID */
    private Long candidateId;

    /** 候选人姓名 */
    private String candidateName;

    /** 职位JD */
    private String jobDescription;

    /** 面试题列表 */
    private List<InterviewQuestionDTO> questions;

    /** 生成时间 */
    private LocalDateTime generatedAt;
}
