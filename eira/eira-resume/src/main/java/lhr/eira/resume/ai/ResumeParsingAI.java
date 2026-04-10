package lhr.eira.resume.ai;

import dev.langchain4j.http.client.HttpClientBuilder;
import dev.langchain4j.http.client.jdk.JdkHttpClientBuilder;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import lhr.eira.common.dto.candidate.CandidateDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 简历解析 AI 服务（使用 DeepSeek 外部 API）
 * 把完整内容（文件名+文档内容）都给 AI，让 AI 自己提取信息
 */
@Service
public class ResumeParsingAI {

    private static final Logger log = LoggerFactory.getLogger(ResumeParsingAI.class);

    private final ChatModel chatModel;

    public ResumeParsingAI(
            @Value("${deepseek.api-key}") String apiKey,
            @Value("${deepseek.base-url}") String baseUrl,
            @Value("${deepseek.model}") String model,
            @Value("${deepseek.timeout}") Duration timeout) {
        HttpClientBuilder httpClientBuilder = new JdkHttpClientBuilder();
        this.chatModel = OpenAiChatModel.builder()
                .httpClientBuilder(httpClientBuilder)
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(model)
                .timeout(timeout)
                .build();
        log.info("ResumeParsingAI 初始化完成，使用 DeepSeek 模型: {}", model);
    }

    /**
     * 解析简历：文件名 + 完整内容都给 AI
     */
    public CandidateDTO parse(String resumeText, String filename) {
        if (resumeText == null || resumeText.trim().isEmpty()) {
            CandidateDTO dto = new CandidateDTO();
            dto.setName("未知");
            return dto;
        }

        log.info("开始使用 DeepSeek AI 解析简历，文本长度: {} 字符, 文件名: {}", resumeText.length(), filename);

        // 构造强大的 Prompt，把文件名和完整内容都给 AI
        String prompt = buildParsingPrompt(resumeText, filename);

        try {
            String response = chatModel.chat(prompt);
            log.info("DeepSeek 解析结果: {}", response);

            CandidateDTO dto = parseJsonResponse(response, resumeText, filename);

            log.info("简历解析完成 - 姓名: {}, 电话: {}, 学历: {}, 工作年限: {}",
                    dto.getName(), dto.getPhone(), dto.getEducation(), dto.getExperienceYears());

            return dto;

        } catch (Exception e) {
            log.error("DeepSeek 解析失败: {}", e.getMessage(), e);
            CandidateDTO dto = new CandidateDTO();
            dto.setName("未知");
            dto.setRawResumeText(resumeText);
            return dto;
        }
    }

    /**
     * 兼容旧接口
     */
    public CandidateDTO parse(String resumeText) {
        return parse(resumeText, "未知文件名");
    }

    /**
     * 构建解析 Prompt
     */
    private String buildParsingPrompt(String resumeText, String filename) {
        return """
                你是一个专业的简历信息提取专家。你需要从以下简历内容中提取信息。

                重要原则：
                1. 仔细阅读简历的全部内容，包括表格内容
                2. 姓名通常是2-4个汉字，在简历开头或个人信息区域
                3. 注意识别表格中的信息，表格中可能包含姓名
                4. 如果看到"李忠兴"、"张三"等，明显是人名的地方，要提取出来
                5. 排除职位名称（如"Java开发工程师"不是姓名）
                6. 注意文件名可能暗示姓名，如"李忠兴简历.docx"表示姓名是李忠兴

                请按以下JSON格式返回，字段为null表示未找到：
                {
                    "name": "姓名（2-4个汉字）",
                    "phone": "手机号",
                    "email": "邮箱",
                    "education": "学历",
                    "skills": "技能（逗号分隔）",
                    "experienceYears": 工作年限（数字）,
                    "rawResumeText": "原文"
                }

                只返回JSON，不要其他内容。

                文件名：""" + filename + """

                简历内容：
                """ + resumeText;
    }

    /**
     * 解析 JSON 响应
     */
    private CandidateDTO parseJsonResponse(String response, String originalText, String filename) {
        CandidateDTO dto = new CandidateDTO();

        try {
            String json = cleanJson(response);

            // 解析各个字段
            dto.setName(extractField(json, "name"));
            dto.setPhone(extractField(json, "phone"));
            dto.setEmail(extractField(json, "email"));
            dto.setEducation(extractField(json, "education"));
            dto.setSkills(extractField(json, "skills"));

            // 解析工作年限
            String expStr = extractField(json, "experienceYears");
            if (expStr != null && expStr.matches("\\d+")) {
                dto.setExperienceYears(Integer.parseInt(expStr));
            }

            // 如果姓名为空或未知，尝试从文件名和原文中智能识别
            if (dto.getName() == null || "未知".equals(dto.getName()) || "null".equals(dto.getName())) {
                String intelligentName = extractNameIntelligently(originalText, filename);
                if (intelligentName != null) {
                    log.info("智能识别到姓名: {}", intelligentName);
                    dto.setName(intelligentName);
                }
            }

            dto.setRawResumeText(originalText);

        } catch (Exception e) {
            log.error("解析响应失败: {}", e.getMessage());
            dto.setName("未知");
            dto.setRawResumeText(originalText);
        }

        return dto;
    }

    /**
     * 智能从文件名和原文中识别姓名
     */
    private String extractNameIntelligently(String text, String filename) {
        // 1. 先从文件名中尝试提取姓名
        if (filename != null && !filename.isEmpty()) {
            String nameFromFile = extractNameFromFilename(filename);
            if (nameFromFile != null) {
                log.info("从文件名提取到姓名: {}", nameFromFile);
                return nameFromFile;
            }
        }

        // 2. 如果文件名没有，从文本内容中识别
        if (text == null || text.length() < 10) {
            return null;
        }

        // 截取前500字符（姓名通常在开头）
        String head = text.substring(0, Math.min(500, text.length()));

        // 构造专门的提取 Prompt
        String prompt = """
                从以下文本中识别求职者的姓名。

                规则：
                1. 姓名是2-4个汉字
                2. 通常出现在文本开头
                3. 常见姓氏：李、王、张、刘、陈、杨、赵、黄、周、吴、徐、孙、胡、朱、高、林、何、郭、马、罗、梁、宋、郑、谢、韩、唐、冯、于、董、萧、程、曹、袁、邓、许、傅、沈、曾、彭、吕、苏、卢、蒋、蔡、贾、丁、魏、薛、叶、阎、余、潘、杜、戴、夏、钟、汪、田、任、姜、范、方、石、姚、谭、廖、邹、熊、金、陆、郝、孔、白、崔、康、毛、邱、秦、江、史、顾、侯、邵、孟、龙、万、段、雷、钱、汤、尹、黎、易、常、武、乔、贺、赖、龚、文

                只返回姓名本身，不要解释。如果找不到，返回"未找到"。

                文本：
                """ + head;

        try {
            String result = chatModel.chat(prompt).trim();
            if (result.length() >= 2 && result.length() <= 4 && result.matches("[\\u4e00-\\u9fa5]+")) {
                return result;
            }
        } catch (Exception e) {
            log.debug("智能提取姓名失败: {}", e.getMessage());
        }

        return null;
    }

    /**
     * 从文件名中提取姓名
     */
    private String extractNameFromFilename(String filename) {
        if (filename == null || filename.isEmpty()) {
            return null;
        }

        // 移除扩展名
        String nameWithoutExt = filename.replaceAll("\\.(pdf|doc|docx)$", "");

        // 模式1：李忠兴简历
        if (nameWithoutExt.matches("[\\u4e00-\\u9fa5]{2,4}简历")) {
            return nameWithoutExt.replace("简历", "");
        }

        // 模式2：xxx_姓名_xxx
        Pattern p = Pattern.compile("[_\\-]?([\\u4e00-\\u9fa5]{2,4})[_\\-]?");
        Matcher m = p.matcher(nameWithoutExt);
        while (m.find()) {
            String potentialName = m.group(1);
            // 排除常见非姓名词
            if (!potentialName.matches(".*(简历|岗位|经验|学历|本科|硕士|博士|应届|工作).*")) {
                return potentialName;
            }
        }

        return null;
    }

    /**
     * 清洗 JSON 字符串
     */
    private String cleanJson(String response) {
        String json = response.trim();
        if (json.contains("```json")) {
            json = json.substring(json.indexOf("```json") + 7);
        }
        if (json.contains("```")) {
            json = json.substring(0, json.lastIndexOf("```"));
        }
        if (json.contains("{")) {
            int start = json.indexOf("{");
            int end = json.lastIndexOf("}");
            if (end > start) {
                json = json.substring(start, end + 1);
            }
        }
        return json;
    }

    /**
     * 从 JSON 中提取字段
     */
    private String extractField(String json, String fieldName) {
        try {
            // 匹配 "fieldName":"value" 或 "fieldName": "value"
            Pattern p = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*\"([^\"]*)\"");
            Matcher m = p.matcher(json);
            if (m.find()) {
                String value = m.group(1).trim();
                if (!value.isEmpty() && !"null".equalsIgnoreCase(value) && !"undefined".equalsIgnoreCase(value)) {
                    return value;
                }
            }

            // 匹配 "fieldName": 数字
            p = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*(\\d+)");
            m = p.matcher(json);
            if (m.find()) {
                return m.group(1).trim();
            }

            // 匹配 "fieldName": null
            p = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*null");
            m = p.matcher(json);
            if (m.find()) {
                return null;
            }
        } catch (Exception e) {
            log.debug("提取字段 {} 失败: {}", fieldName, e.getMessage());
        }
        return null;
    }
}
