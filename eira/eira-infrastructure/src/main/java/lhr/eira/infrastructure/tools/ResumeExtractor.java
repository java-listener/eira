package lhr.eira.infrastructure.tools;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lhr.eira.common.dto.candidate.CandidateDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 简历信息提取工具
 * 使用 @Tool 注解，让 AI 自动调用来提取简历结构化信息
 */
public class ResumeExtractor {

    private static final Logger log = LoggerFactory.getLogger(ResumeExtractor.class);

    /**
     * 提取简历中的结构化信息
     *
     * @param resumeText 简历的完整文本内容
     * @return 返回 JSON 格式的候选人信息
     */
    @Tool("当需要从简历文本中提取候选人信息时调用此工具")
    public String extractCandidateInfo(@ToolMemoryId String memoryId, String resumeText) {
        log.info("AI 调用简历提取工具，文本长度: {}", resumeText != null ? resumeText.length() : 0);

        // 注意：这个工具返回给 AI，AI 会根据返回内容继续处理
        // 实际解析逻辑由 AI 模型完成，我们只需要提供足够的上下文信息

        // 直接返回简历文本，让 AI 处理
        return "请从以下简历中提取信息：\n" + resumeText;
    }

    /**
     * 提取简历中的姓名
     * 中国常见姓氏：李、王、张、刘、陈、杨、赵、黄、周、吴、徐、孙、胡、朱、高、林、何、郭、马、罗、梁、宋、郑、谢、韩、唐等
     */
    @Tool("提取简历中的姓名，通常在简历开头位置，2-4个汉字")
    public String extractName(String resumeText) {
        String[] commonSurnames = {
            "李", "王", "张", "刘", "陈", "杨", "赵", "黄", "周", "吴",
            "徐", "孙", "胡", "朱", "高", "林", "何", "郭", "马", "罗",
            "梁", "宋", "郑", "谢", "韩", "唐", "冯", "于", "董", "萧",
            "程", "曹", "袁", "邓", "许", "傅", "沈", "曾", "彭", "吕"
        };

        String head = resumeText.substring(0, Math.min(150, resumeText.length()));

        for (String surname : commonSurnames) {
            String pattern = surname + "[\\u4e00-\\u9fa5]{1,3}";
            java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher m = p.matcher(head);
            if (m.find()) {
                return m.group();
            }
        }
        return "未知";
    }

    /**
     * 提取手机号
     */
    @Tool("提取简历中的手机号码，格式如138xxxx1234")
    public String extractPhone(String resumeText) {
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("1[3-9]\\d{9}");
        java.util.regex.Matcher m = p.matcher(resumeText);
        if (m.find()) {
            return m.group();
        }
        return null;
    }

    /**
     * 提取邮箱
     */
    @Tool("提取简历中的电子邮箱地址")
    public String extractEmail(String resumeText) {
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
        java.util.regex.Matcher m = p.matcher(resumeText);
        if (m.find()) {
            return m.group();
        }
        return null;
    }

    /**
     * 提取工作年限
     */
    @Tool("从简历中提取工作年限，返回数字")
    public Integer extractExperienceYears(String resumeText) {
        // 匹配 "n年工作经验" 或 "工作n年"
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("(\\d+)年.*经验|工作(\\d+)年");
        java.util.regex.Matcher m = p.matcher(resumeText);
        if (m.find()) {
            if (m.group(1) != null) {
                return Integer.parseInt(m.group(1));
            }
            if (m.group(2) != null) {
                return Integer.parseInt(m.group(2));
            }
        }
        return null;
    }

    /**
     * 提取学历
     */
    @Tool("提取简历中的最高学历，如博士、硕士、本科、大专等")
    public String extractEducation(String resumeText) {
        String[] levels = {"博士", "硕士", "研究生", "本科", "大学", "大专", "高中", "中专", "技校"};
        for (String level : levels) {
            if (resumeText.contains(level)) {
                return level;
            }
        }
        return null;
    }

    /**
     * 提取技能
     */
    @Tool("提取简历中的核心技能列表，用逗号分隔")
    public String extractSkills(String resumeText) {
        // 提取常见技能关键词
        String[] commonSkills = {
            "Java", "Python", "JavaScript", "Go", "Rust", "C++", "C#", "PHP", "Ruby", "Swift",
            "Spring", "Django", "Flask", "Vue", "React", "Angular", "Node.js",
            "MySQL", "PostgreSQL", "MongoDB", "Redis", "Elasticsearch",
            "Docker", "Kubernetes", "Jenkins", "Git", "Linux",
            "AI", "Machine Learning", "Deep Learning", "NLP",
            "Spring Boot", "Spring Cloud", "Microservices"
        };

        StringBuilder skills = new StringBuilder();
        for (String skill : commonSkills) {
            if (resumeText.contains(skill)) {
                if (skills.length() > 0) {
                    skills.append(",");
                }
                skills.append(skill);
            }
        }
        return skills.length() > 0 ? skills.toString() : null;
    }
}
