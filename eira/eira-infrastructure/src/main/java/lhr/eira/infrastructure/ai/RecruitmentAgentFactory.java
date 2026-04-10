package lhr.eira.infrastructure.ai;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import lhr.eira.common.dto.candidate.CandidateDTO;
import lhr.eira.infrastructure.tools.EmailTools;
import lhr.eira.infrastructure.tools.ScheduleTools;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 招聘 Agent 工厂
 * 使用 AiServices.builder() 构建 Agent
 * 手动管理对话历史：自己从 Redis 存取，自己拼 Prompt
 */
@Component
public class RecruitmentAgentFactory {

    private static final String SYSTEM_PROMPT = """
        你是一名专业的企业招聘助理，面试官帮你生成问题、安排面试日程以及回答公司政策问题。
        你的职责包括：筛选简历、辅助面试、发送邮件。在安排日程或发邮件前，请再次向用户确认关键信息。
        语气专业、客观。

        当用户询问关于面试安排、发送邮件等任务时，你可以自动调用相关的工具来完成。
        """;

    private final ChatModel chatLanguageModel;
    private final RedisChatMemory redisChatMemory;
    private final ScheduleTools scheduleTools;
    private final EmailTools emailTools;

    public RecruitmentAgentFactory(ChatModel chatLanguageModel,
                                  RedisChatMemory redisChatMemory,
                                  ScheduleTools scheduleTools,
                                  EmailTools emailTools) {
        this.chatLanguageModel = chatLanguageModel;
        this.redisChatMemory = redisChatMemory;
        this.scheduleTools = scheduleTools;
        this.emailTools = emailTools;
    }

    /**
     * 创建主对话 Agent（不带对话记忆，用于工具调用）
     */
    public RecruitmentAgent createActionAgent() {
        return AiServices.builder(RecruitmentAgent.class)
                .chatModel(chatLanguageModel)
                .tools(scheduleTools, emailTools)
                .build();
    }

    /**
     * 对话（手动管理会话历史）
     */
    public String chat(String sessionId, String userMessage) {
        // 1. 从 Redis 取历史
        List<RedisChatMemory.ChatMessage> history = redisChatMemory.getMessages(sessionId);

        // 2. 手动拼上下文
        StringBuilder contextBuilder = new StringBuilder();
        for (RedisChatMemory.ChatMessage msg : history) {
            if ("user".equals(msg.getRole())) {
                contextBuilder.append("用户：").append(msg.getContent()).append("\n");
            } else {
                contextBuilder.append("助手：").append(msg.getContent()).append("\n");
            }
        }

        // 3. 拼接完整 Prompt
        String fullPrompt = SYSTEM_PROMPT + "\n\n" + contextBuilder.toString() + "用户：" + userMessage + "\n助手：";

        // 4. 调用 AI
        String response = chatLanguageModel.chat(fullPrompt);

        // 5. 存回 Redis
        redisChatMemory.addUserMessage(sessionId, userMessage);
        redisChatMemory.addAiMessage(sessionId, response);

        return response;
    }

    /**
     * 结构化提取（无对话记忆）
     */
    public CandidateDTO extractProfile(String resumeText) {
        RecruitmentAgent agent = createActionAgent();
        return agent.extractProfile(resumeText);
    }

    /**
     * 生成面试题（无对话记忆）
     */
    public String generateInterviewQuestions(String resumeText, String jobDescription) {
        RecruitmentAgent agent = createActionAgent();
        return agent.generateInterviewQuestions(resumeText, jobDescription);
    }

    /**
     * 分析优缺点（无对话记忆）
     */
    public String analyzeProsCons(String resumeText) {
        RecruitmentAgent agent = createActionAgent();
        return agent.analyzeProsCons(resumeText);
    }

    /**
     * 清除会话记忆
     */
    public void clearMemory(String sessionId) {
        redisChatMemory.clear(sessionId);
    }
}
