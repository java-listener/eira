package lhr.eira.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 面试状态枚举
 */
@Getter
@AllArgsConstructor
public enum InterviewStatus {
    SCHEDULED("SCHEDULED", "已预约"),
    COMPLETED("COMPLETED", "已完成"),
    CANCELLED("CANCELLED", "已取消"),
    OFFERED("OFFERED", "已发Offer");

    private final String code;
    private final String description;
}
