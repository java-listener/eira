package lhr.eira.common.dto.action;

import lombok.Data;

/**
 * 发送Offer DTO
 */
@Data
public class SendOfferDTO {
    /** 候选人ID */
    private Long candidateId;

    /** 候选人姓名 */
    private String candidateName;

    /** 候选人邮箱 */
    private String email;

    /** Offer薪资 */
    private String salary;

    /** 邮件类型：OFFER / REJECT */
    private String type;

    /** 邮件正文 */
    private String content;

    /** 发送结果 */
    private String result;

    /** 是否成功 */
    private Boolean success;
}
