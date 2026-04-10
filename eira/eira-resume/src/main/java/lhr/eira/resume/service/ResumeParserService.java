package lhr.eira.resume.service;

import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 简历结构化信息提取服务
 * 使用 AI (DeepSeek) 从简历文本中提取：姓名、电话、邮箱，工作年限、学历等
 */
@Service
public class ResumeParserService {

    private static final Logger log = LoggerFactory.getLogger(ResumeParserService.class);

    private final ChatModel chatModel;

    public ResumeParserService(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    /**
     * 从简历文本中提取结构化信息
     */
    public ParsedResume parse(String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) {
            return new ParsedResume();
        }

        // 限制文本长度，避免token过多
        String textToProcess = rawText.length() > 2000 ? rawText.substring(0, 2000) : rawText;

        log.info("开始使用AI提取简历信息，文本长度: {}", textToProcess.length());

        try {
            String prompt = String.format("""
                请从以下简历文本中提取结构化信息，以JSON格式返回。

                要求：
                1. 只返回JSON，不要其他内容
                2. JSON格式：{"姓名":"xxx","电话":"xxx","邮箱":"xxx","工作年限":数字或null,"学历":"xxx","技能":"技能1,技能2,..."}

                简历文本：
                %s

                返回格式：
                """, textToProcess);

            String response = chatModel.chat(prompt);
            log.info("AI提取结果: {}", response);

            // 解析JSON响应
            return parseJsonResponse(response);

        } catch (Exception e) {
            log.error("AI提取简历信息失败: {}", e.getMessage(), e);
            return new ParsedResume();
        }
    }

    /**
     * 解析 AI 返回的 JSON 响应
     */
    private ParsedResume parseJsonResponse(String jsonStr) {
        ParsedResume result = new ParsedResume();

        try {
            // 清理JSON字符串，提取花括号内的内容
            String json = jsonStr.trim();
            if (json.contains("{")) {
                int start = json.indexOf("{");
                int end = json.lastIndexOf("}");
                if (end > start) {
                    json = json.substring(start, end + 1);
                }
            }

            // 解析姓名
            result.name = extractJsonField(json, "姓名");

            // 解析电话
            result.phone = extractJsonField(json, "电话");

            // 解析邮箱
            result.email = extractJsonField(json, "邮箱");

            // 解析工作年限
            String experience = extractJsonField(json, "工作年限");
            if (experience != null && !experience.equals("null") && !experience.isEmpty()) {
                try {
                    result.experienceYears = Integer.parseInt(experience.replaceAll("[^0-9]", ""));
                } catch (NumberFormatException e) {
                    // 忽略解析错误
                }
            }

            // 解析学历
            result.education = extractJsonField(json, "学历");

            // 解析技能
            result.skills = extractJsonField(json, "技能");

            log.info("AI解析完成，姓名: {}，电话: {}，学历: {}",
                    result.name, result.phone, result.education);

        } catch (Exception e) {
            log.error("解析AI响应失败: {}", e.getMessage(), e);
        }

        return result;
    }

    /**
     * 从JSON字符串中提取字段值
     */
    private String extractJsonField(String json, String fieldName) {
        try {
            // 匹配 "字段名":"值" 或 "字段名": "值"
            String pattern = "\"" + fieldName + "\"\\s*:\\s*\"([^\"]+)\"";
            java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher m = p.matcher(json);
            if (m.find()) {
                return m.group(1).trim();
            }

            // 匹配 "字段名": 数字
            pattern = "\"" + fieldName + "\"\\s*:\\s*([0-9]+)";
            p = java.util.regex.Pattern.compile(pattern);
            m = p.matcher(json);
            if (m.find()) {
                return m.group(1).trim();
            }
        } catch (Exception e) {
            log.debug("提取字段{}失败: {}", fieldName, e.getMessage());
        }
        return null;
    }

    /**
     * 从简历文本中提取结构化信息（带文件名参数，已废弃）
     */
    public ParsedResume parse(String rawText, String filename) {
        // 忽略文件名参数
        return parse(rawText);
    }

    /**
     * 解析结果封装
     */
    public static class ParsedResume {
        public String name;
        public String phone;
        public String email;
        public Integer experienceYears;
        public String education;
        public String skills;
    }
}
