package lhr.eira.knowledge.ai;

import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/**
 * 知识库 Agent 接口
 * 使用 AiServices.builder() 构建，实现 RAG 问答
 */
public interface KnowledgeAgent {

    /**
     * 基于知识库的问答
     * AI 会根据检索到的相关文档内容回答问题
     *
     * @param context 检索到的相关文档上下文
     * @param question 用户问题
     * @return AI 生成的回答
     */
    String answer(@V("context") String context, @UserMessage String question);
}
