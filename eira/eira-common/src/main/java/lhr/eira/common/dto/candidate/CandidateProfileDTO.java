package lhr.eira.common.dto.candidate;

import lombok.Data;
import java.util.List;

/**
 * 候选人画像 - AI提取用
 */
@Data
public class CandidateProfileDTO {
    /** 姓名 */
    private String name;

    /** 手机号 */
    private String phone;

    /** 邮箱 */
    private String email;

    /** 学历 */
    private String education;

    /** 工作年限 */
    private Integer experienceYears;

    /** 技能列表 */
    private List<String> skills;

    /** 核心优势（AI生成） */
    private String coreStrengths;

    /** 潜在不足（AI生成） */
    private String potentialWeaknesses;
}
