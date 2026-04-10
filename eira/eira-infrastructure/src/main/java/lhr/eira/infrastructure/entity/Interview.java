package lhr.eira.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.*;
import lhr.eira.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 面试记录实体类
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("interviews")
public class Interview extends BaseEntity {

    /** 候选人ID */
    private Long candidateId;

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

    /** 是否已发送Offer：0-未发送 1-已发送 */
    private Integer offerSent;

    /** 状态：SCHEDULED / COMPLETED / CANCELLED / OFFERED */
    private String status;
}
