package lhr.eira.interview.service;

import dev.langchain4j.model.chat.ChatModel;
import lhr.eira.infrastructure.ai.RedisChatMemory;
import lhr.eira.infrastructure.entity.Candidate;
import lhr.eira.infrastructure.service.CandidateService;
import lhr.eira.interview.ai.InterviewCopilotAgent;
import lhr.eira.interview.ai.InterviewCopilotAgentFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 面试对话服务
 * AI 作为"技术顾问"角色提供沉浸式辅助
 *
 * 使用 Redis ChatMemory 维护长对话上下文
 */
@Service
public class InterviewChatService {

    private static final Logger log = LoggerFactory.getLogger(InterviewChatService.class);

    private final InterviewCopilotAgentFactory interviewCopilotAgentFactory;
    private final CandidateService candidateService;
    private final RedisChatMemory redisChatMemory;
    private final ChatModel chatLanguageModel;

    public InterviewChatService(InterviewCopilotAgentFactory interviewCopilotAgentFactory,
                               CandidateService candidateService,
                               RedisChatMemory redisChatMemory,
                               ChatModel chatLanguageModel) {
        this.interviewCopilotAgentFactory = interviewCopilotAgentFactory;
        this.candidateService = candidateService;
        this.redisChatMemory = redisChatMemory;
        this.chatLanguageModel = chatLanguageModel;
    }

    /**
     * 面试对话 - 沉浸式辅助
     * AI 根据简历和对话上下文，提供面试建议和追问
     *
     * @param candidateId 候选人ID
     * @param userMessage 面试官的问题或指令
     * @return AI 的建议或回答
     */
    public String chat(Long candidateId, String userMessage) {
        log.info("面试对话，候选人ID: {}，消息长度: {}", candidateId, userMessage != null ? userMessage.length() : 0);

        // 1. 获取候选人简历
        Candidate candidate = candidateService.getById(candidateId);
        if (candidate == null) {
            throw new RuntimeException("候选人不存在，ID: " + candidateId);
        }
        String resumeText = candidate.getRawResumeText();
        if (resumeText == null || resumeText.trim().isEmpty()) {
            throw new RuntimeException("候选人简历为空");
        }

        // 2. 获取历史消息构建上下文
        String sessionKey = "interview:" + candidateId;
        List<RedisChatMemory.ChatMessage> history = redisChatMemory.getMessages(sessionKey);

        // 3. 构建完整 Prompt（简历 + 历史上下文）
        String response = chatWithContext(resumeText, history, userMessage);

        // 4. 存储对话历史到 Redis
        redisChatMemory.addUserMessage(sessionKey, userMessage);
        redisChatMemory.addAiMessage(sessionKey, response);

        log.info("AI回复长度: {} 字符", response.length());
        return response;
    }

    /**
     * 面试对话 - 流式输出
     */
    public void chatStream(Long candidateId, String userMessage, OutputStream outputStream) throws Exception {
        log.info("流式面试对话，候选人ID: {}，消息长度: {}", candidateId, userMessage != null ? userMessage.length() : 0);

        // 1. 获取候选人简历
        Candidate candidate = candidateService.getById(candidateId);
        if (candidate == null) {
            outputStream.write("ERROR: 候选人不存在，ID: ".getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
            return;
        }
        String resumeText = candidate.getRawResumeText();
        if (resumeText == null || resumeText.trim().isEmpty()) {
            outputStream.write("ERROR: 候选人简历为空".getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
            return;
        }

        // 2. 获取历史消息构建上下文
        String sessionKey = "interview:" + candidateId;
        List<RedisChatMemory.ChatMessage> history = redisChatMemory.getMessages(sessionKey);

        // 3. 构建完整 Prompt
        String prompt = buildPrompt(resumeText, history, userMessage);
        log.info("构建Prompt完成，总长度: {} 字符", prompt.length());

        try {
            // 4. 调用AI并流式输出
            String fullResponse = chatLanguageModel.chat(prompt);

            // 5. 逐字符/逐词输出实现流式效果
            int chunkSize = 5; // 每5个字符输出一次
            for (int i = 0; i < fullResponse.length(); i += chunkSize) {
                int end = Math.min(i + chunkSize, fullResponse.length());
                String chunk = fullResponse.substring(i, end);
                outputStream.write(chunk.getBytes(StandardCharsets.UTF_8));
                outputStream.flush();
                Thread.sleep(20); // 模拟打字效果
            }

            // 6. 存储对话历史到 Redis
            redisChatMemory.addUserMessage(sessionKey, userMessage);
            redisChatMemory.addAiMessage(sessionKey, fullResponse);

            log.info("流式输出完成，AI回复长度: {} 字符", fullResponse.length());

        } catch (Exception e) {
            log.error("流式对话失败", e);
            outputStream.write(("ERROR: " + e.getMessage()).getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
        }
    }

    private String buildPrompt(String resumeText, List<RedisChatMemory.ChatMessage> history, String userMessage) {
        StringBuilder contextBuilder = new StringBuilder();
        contextBuilder.append("【候选人简历摘要】\n").append(resumeText).append("\n\n");
        if (!history.isEmpty()) {
            contextBuilder.append("【面试对话历史】\n");
            for (var msg : history) {
                if ("user".equals(msg.getRole())) {
                    contextBuilder.append("面试官：").append(msg.getContent()).append("\n");
                } else {
                    contextBuilder.append("AI助手：").append(msg.getContent()).append("\n");
                }
            }
            contextBuilder.append("\n");
        }
        contextBuilder.append("面试官：").append(userMessage).append("\n");
        contextBuilder.append("AI助手（技术顾问）：");
        return contextBuilder.toString();
    }

    /**
     * 使用上下文构建 Prompt 并调用 AI
     */
    private String chatWithContext(String resumeText,
                                   List<RedisChatMemory.ChatMessage> history,
                                   String userMessage) {
        StringBuilder contextBuilder = new StringBuilder();
        contextBuilder.append("【候选人简历摘要】\n").append(resumeText).append("\n\n");
        if (!history.isEmpty()) {
            contextBuilder.append("【面试对话历史】\n");
            for (var msg : history) {
                if ("user".equals(msg.getRole())) {
                    contextBuilder.append("面试官：").append(msg.getContent()).append("\n");
                } else {
                    contextBuilder.append("AI助手：").append(msg.getContent()).append("\n");
                }
            }
            contextBuilder.append("\n");
        }
        contextBuilder.append("面试官：").append(userMessage).append("\n");
        contextBuilder.append("AI助手（技术顾问）：");

        String prompt = contextBuilder.toString();
        log.info("构建Prompt完成，总长度: {} 字符", prompt.length());

        try {
            String response = chatLanguageModel.chat(prompt);
            log.info("AI响应长度: {} 字符", response.length());
            return response;
        } catch (Exception e) {
            log.error("调用AI模型失败", e);
            throw new RuntimeException("AI服务调用失败: " + e.getMessage(), e);
        }
    }

    /**
     * 生成面试题
     * AI 根据候选人简历内容自动生成面试题
     *
     * @param candidateId 候选人ID
     * @return 面试题
     */
    public String generateQuestions(Long candidateId) {
        log.info("生成面试题，候选人ID: {}", candidateId);

        Candidate candidate = candidateService.getById(candidateId);
        if (candidate == null) {
            throw new RuntimeException("候选人不存在，ID: " + candidateId);
        }
        String resumeText = candidate.getRawResumeText();
        if (resumeText == null || resumeText.trim().isEmpty()) {
            throw new RuntimeException("候选人简历为空");
        }

        InterviewCopilotAgent agent = interviewCopilotAgentFactory.create();
        // AI 自己从简历推断岗位并生成面试题
        return agent.generateQuestions(resumeText);
    }

    /**
     * 分析候选人优缺点
     *
     * @param candidateId 候选人ID
     * @param interviewNotes 面试记录（可选）
     * @return 优缺点分析
     */
    public String analyzeProsCons(Long candidateId, String interviewNotes) {
        log.info("分析候选人优缺点，候选人ID: {}", candidateId);

        Candidate candidate = candidateService.getById(candidateId);
        if (candidate == null) {
            throw new RuntimeException("候选人不存在，ID: " + candidateId);
        }
        String resumeText = candidate.getRawResumeText();
        if (resumeText == null || resumeText.trim().isEmpty()) {
            throw new RuntimeException("候选人简历为空");
        }

        InterviewCopilotAgent agent = interviewCopilotAgentFactory.create();
        return agent.analyzeProsCons(resumeText, interviewNotes != null ? interviewNotes : "");
    }

    /**
     * 清除面试对话历史
     */
    public void clearHistory(Long candidateId) {
        String sessionKey = "interview:" + candidateId;
        redisChatMemory.clear(sessionKey);
        log.info("已清除候选人 {} 的面试对话历史", candidateId);
    }
}
