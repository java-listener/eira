package lhr.eira.common.dto.knowledge;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 文档信息 DTO
 */
@Data
public class DocumentDTO {
    /** 主键ID */
    private Long id;

    /** 文档标题 */
    private String title;

    /** 文档内容 */
    private String content;

    /** 文档类型：EMPLOYEE_MANUAL / POLICY / PROCEDURE */
    private String docType;

    /** 来源 */
    private String source;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
