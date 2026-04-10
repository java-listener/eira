package lhr.eira.interview.ai;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.stereotype.Component;

/**
 * Interview Copilot Agent 工厂
 * 使用 AiServices.builder() + @SystemMessage + @UserMessage 构建 Prompt Templates
 */
@Component
public class InterviewCopilotAgentFactory {

    private final ChatModel chatLanguageModel;

    public InterviewCopilotAgentFactory(ChatModel chatLanguageModel) {
        this.chatLanguageModel = chatLanguageModel;
    }

    /**
     * 创建面试 Copilot Agent
     * - generateQuestions(): 根据 JD 和简历生成面试题
     * - analyzeProsCons(): 分析候选人优缺点
     *
     * AiServices 会自动处理 @SystemMessage/@UserMessage Prompt 模板
     */
    public InterviewCopilotAgent create() {
        return AiServices.builder(InterviewCopilotAgent.class)
                .chatModel(chatLanguageModel)
                .build();
    }
}
