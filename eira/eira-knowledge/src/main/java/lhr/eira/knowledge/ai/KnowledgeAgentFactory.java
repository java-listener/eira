package lhr.eira.knowledge.ai;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.SystemMessage;
import org.springframework.stereotype.Component;

/**
 * 知识库 Agent 工厂
 */
@Component
public class KnowledgeAgentFactory {

    private final ChatModel chatLanguageModel;

    public KnowledgeAgentFactory(ChatModel chatLanguageModel) {
        this.chatLanguageModel = chatLanguageModel;
    }

    /**
     * 创建知识库 Agent
     */
    @SystemMessage("你是一个专业的企业知识助手。请根据以下上下文内容回答用户的问题。\n" +
            "要求：\n" +
            "1. 如果上下文中包含相关信息，请基于上下文进行回答\n" +
            "2. 如果上下文中没有相关信息，请说明\"我没有找到相关的信息\"\n" +
            "3. 回答要准确、简洁、有条理\n\n" +
            "上下文内容：\n" +
            "{{context}}")
    public KnowledgeAgent create() {
        return AiServices.builder(KnowledgeAgent.class)
                .chatModel(chatLanguageModel)
                .build();
    }
}
