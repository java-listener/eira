package lhr.eira.common.dto.candidate;

import lombok.Data;

/**
 * 简历上传响应 DTO
 */
@Data
public class ResumeUploadDTO {
    /** 候选人ID */
    private Long candidateId;

    /** 姓名 */
    private String name;

    /** 上传状态 */
    private String status;

    /** 解析状态：PARSING / SUCCESS / FAILED */
    private String parseStatus;

    /** 失败原因（如有） */
    private String errorMessage;
}
