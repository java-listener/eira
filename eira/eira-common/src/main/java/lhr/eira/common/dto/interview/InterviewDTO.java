package lhr.eira.common.dto.interview;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 面试信息 DTO
 */
@Data
public class InterviewDTO {
    /** 主键ID */
    private Long id;

    /** 候选人ID */
    private Long candidateId;

    /** 候选人姓名 */
    private String candidateName;

    /** 面试时间 */
    private LocalDateTime interviewTime;

    /** 面试官姓名 */
    private String interviewerName;

    /** 面试类型：TECH / HR / FINAL */
    private String interviewType;

    /** 面试记录 */
    private String interviewNotes;

    /** AI评估建议 */
    private String aiSuggestions;

    /** Offer薪资 */
    private String offerSalary;

    /** 是否已发送Offer：0 / 1 */
    private Integer offerSent;

    /** 状态：SCHEDULED / COMPLETED / CANCELLED / OFFERED */
    private String status;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
