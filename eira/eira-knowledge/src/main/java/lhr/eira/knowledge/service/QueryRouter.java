package lhr.eira.knowledge.service;

import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Query Router - 查询路由
 * 功能：区分用户查询类型（查人/查文档/通用对话）
 *
 * 使用 LLM 进行意图识别，比关键词匹配更准确
 */
@Service
public class QueryRouter {

    private static final Logger log = LoggerFactory.getLogger(QueryRouter.class);

    private final ChatModel chatLanguageModel;

    /**
     * 查询类型枚举
     */
    public enum QueryType {
        SEARCH_CANDIDATE,    // 搜索候选人
        SEARCH_KNOWLEDGE,    // 搜索知识库
        GENERAL_CHAT         // 通用对话
    }

    public QueryRouter(ChatModel chatLanguageModel) {
        this.chatLanguageModel = chatLanguageModel;
    }

    /**
     * 识别查询类型
     */
    public QueryType classify(String query) {
        if (query == null || query.trim().isEmpty()) {
            return QueryType.GENERAL_CHAT;
        }

        // 使用 LLM 进行意图识别
        return classifyByLLM(query.trim());
    }

    /**
     * 使用 LLM 进行精细意图识别
     */
    private QueryType classifyByLLM(String query) {
        String prompt = String.format("""
                请判断以下用户查询属于哪种类型，只能返回选项编号（1、2 或 3）：

                1. SEARCH_CANDIDATE - 当用户询问候选人、简历、人才、面试等相关内容
                   例如："找个Java开发"、"张三的简历"、"安排李四面试"
                2. SEARCH_KNOWLEDGE - 当用户询问公司政策、流程、制度、手册、福利等知识库相关内容
                   例如："年假怎么算"、"入职体检报销标准"、"加班费规定"
                3. GENERAL_CHAT - 当用户进行普通对话、问候、闲聊或不涉及上述两类的问题
                   例如："你好"、"今天天气怎么样"、"谢谢"

                用户查询：%s

                请只返回选项编号（1、2 或 3），不要返回其他内容。
                """, query);

        try {
            String response = chatLanguageModel.chat(prompt).trim();

            log.info("查询: '{}' -> LLM分类: {}", query, response);

            if (response.contains("1")) {
                return QueryType.SEARCH_CANDIDATE;
            } else if (response.contains("2")) {
                return QueryType.SEARCH_KNOWLEDGE;
            } else {
                return QueryType.GENERAL_CHAT;
            }
        } catch (Exception e) {
            log.error("LLM意图分类失败，默认返回通用对话", e);
            return QueryType.GENERAL_CHAT;
        }
    }

    /**
     * 获取路由说明
     */
    public String getRoutingExplanation(QueryType type) {
        return switch (type) {
            case SEARCH_CANDIDATE -> "将查询简历库，搜索相关候选人";
            case SEARCH_KNOWLEDGE -> "将查询知识库，检索相关文档";
            case GENERAL_CHAT -> "将进行AI对话";
        };
    }
}
