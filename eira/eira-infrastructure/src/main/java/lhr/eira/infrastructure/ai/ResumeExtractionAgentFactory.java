package lhr.eira.infrastructure.ai;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import lhr.eira.infrastructure.tools.ResumeExtractor;
import org.springframework.stereotype.Component;

/**
 * 简历提取 Agent 工厂
 * 使用 AiServices.builder() + @Tool 绑定工具
 */
@Component
public class ResumeExtractionAgentFactory {

    private final ChatModel chatLanguageModel;

    public ResumeExtractionAgentFactory(ChatModel chatLanguageModel) {
        this.chatLanguageModel = chatLanguageModel;
    }

    /**
     * 创建简历提取 Agent（绑定工具）
     */
    public ResumeExtractionAgent create() {
        return AiServices.builder(ResumeExtractionAgent.class)
                .chatModel(chatLanguageModel)
                .tools(new ResumeExtractor())  // 绑定工具
                .build();
    }
}
