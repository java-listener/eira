package lhr.eira.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 候选人状态枚举
 */
@Getter
@AllArgsConstructor
public enum CandidateStatus {
    NEW("NEW", "新增"),
    INTERVIEWING("INTERVIEWING", "面试中"),
    HIRED("HIRED", "已入职"),
    REJECTED("REJECTED", "已拒绝");

    private final String code;
    private final String description;
}
