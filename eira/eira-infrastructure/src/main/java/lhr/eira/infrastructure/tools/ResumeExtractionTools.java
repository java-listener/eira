package lhr.eira.infrastructure.tools;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lhr.eira.common.dto.candidate.CandidateDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 简历信息提取工具
 * AI 通过此工具自动从简历文本中提取结构化信息
 */
public class ResumeExtractionTools {

    private static final Logger log = LoggerFactory.getLogger(ResumeExtractionTools.class);

    /**
     * 从简历文本中提取结构化信息
     *
     * @param resumeText 简历文本内容
     * @return JSON 格式的结构化信息
     */
    @Tool("从简历文本中提取结构化信息，包括：姓名、电话、邮箱、工作年限、学历、技能")
    public String extractResumeInfo(String resumeText) {
        log.info("简历提取工具被调用，文本长度: {}", resumeText != null ? resumeText.length() : 0);

        // 这个方法实际由调用方（ResumeService）使用 AICent 来调用
        // AI 会自动调用此工具并获取返回的 JSON

        return "请从以下简历文本中提取信息并返回 JSON 格式";
    }

    /**
     * 根据中国姓氏表验证姓名
     *
     * @param text 候选文本
     * @return 提取到的姓名或 null
     */
    @Tool("从文本中提取中国姓名，通常在简历开头位置，常见姓氏包括李、王、张、刘、陈、杨、赵、黄、周、吴、徐、孙、胡、朱、高、林、何、郭、马、罗、梁、宋、郑等")
    public String extractChineseName(String text) {
        // 中国常见姓氏表
        String[] commonSurnames = {
            "李", "王", "张", "刘", "陈", "杨", "赵", "黄", "周", "吴",
            "徐", "孙", "胡", "朱", "高", "林", "何", "郭", "马", "罗",
            "梁", "宋", "郑", "谢", "韩", "唐", "冯", "于", "董", "萧",
            "程", "曹", "袁", "邓", "许", "傅", "沈", "曾", "彭", "吕",
            "苏", "卢", "蒋", "蔡", "贾", "丁", "魏", "薛", "叶", "阎",
            "余", "潘", "杜", "戴", "夏", "钟", "汪", "田", "任", "姜",
            "范", "方", "石", "姚", "康", "孔", "史", "施", "韦", "顾",
            "孟", "覃", "夏", "贺", "龚", "钱", "汤", "尹", "黎", "易"
        };

        if (text == null || text.trim().isEmpty()) {
            return null;
        }

        // 在文本开头查找姓名（通常在前100个字符）
        String head = text.substring(0, Math.min(100, text.length()));

        for (String surname : commonSurnames) {
            // 匹配 姓 + 名（2-3个汉字）
            String pattern = surname + "[\\u4e00-\\u9fa5]{1,3}";
            java.util.regex.Pattern p = java.util.regex.Pattern.compile(pattern);
            java.util.regex.Matcher m = p.matcher(head);
            if (m.find()) {
                return m.group();
            }
        }

        return null;
    }
}
