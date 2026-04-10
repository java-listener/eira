package lhr.eira.common.dto.action;

import lombok.Data;

/**
 * 预约面试 DTO
 */
@Data
public class ScheduleDTO {
    /** 候选人ID */
    private Long candidateId;

    /** 候选人姓名 */
    private String candidateName;

    /** 面试时间 */
    private String interviewTime;

    /** 面试官姓名 */
    private String interviewerName;

    /** 面试类型 */
    private String interviewType;

    /** 附加备注 */
    private String remarks;

    /** 执行结果 */
    private String result;

    /** 是否成功 */
    private Boolean success;
}
