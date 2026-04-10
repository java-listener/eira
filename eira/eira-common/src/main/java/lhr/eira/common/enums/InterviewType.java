package lhr.eira.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 面试类型枚举
 */
@Getter
@AllArgsConstructor
public enum InterviewType {
    TECH("TECH", "技术面试"),
    HR("HR", "HR面试"),
    FINAL("FINAL", "终面");

    private final String code;
    private final String description;
}
