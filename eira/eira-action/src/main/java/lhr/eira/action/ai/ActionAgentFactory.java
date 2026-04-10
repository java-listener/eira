package lhr.eira.action.ai;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import lhr.eira.infrastructure.tools.EmailTools;
import lhr.eira.infrastructure.tools.ResumeSearchTools;
import lhr.eira.infrastructure.tools.ScheduleTools;
import org.springframework.stereotype.Component;

/**
 * Action Agent 工厂
 * 使用 AiServices.builder() 构建 ActionAgent
 * 自动实现：意图识别、工具自动调用
 */
@Component
public class ActionAgentFactory {

    private final ChatModel chatLanguageModel;
    private final ScheduleTools scheduleTools;
    private final EmailTools emailTools;
    private final ResumeSearchTools resumeSearchTools;

    public ActionAgentFactory(ChatModel chatLanguageModel,
                            ScheduleTools scheduleTools,
                            EmailTools emailTools,
                            ResumeSearchTools resumeSearchTools) {
        this.chatLanguageModel = chatLanguageModel;
        this.scheduleTools = scheduleTools;
        this.emailTools = emailTools;
        this.resumeSearchTools = resumeSearchTools;
    }

    /**
     * 创建执行 Agent（带工具调用能力）
     */
    public ActionAgent createActionAgent() {
        return AiServices.builder(ActionAgent.class)
                .chatModel(chatLanguageModel)
                .tools(scheduleTools, emailTools, resumeSearchTools)
                .build();
    }
}
