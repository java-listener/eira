package lhr.eira.action.service;

import lhr.eira.action.ai.ActionAgent;
import lhr.eira.action.ai.ActionAgentFactory;
import lhr.eira.infrastructure.tools.EmailTools;
import lhr.eira.infrastructure.tools.ScheduleTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * 执行服务
 * 封装意图识别和工具调用
 */
@Service
public class ActionService {

    private static final Logger log = LoggerFactory.getLogger(ActionService.class);

    private final ActionAgentFactory actionAgentFactory;
    private final ScheduleTools scheduleTools;
    private final EmailTools emailTools;

    public ActionService(ActionAgentFactory actionAgentFactory,
                        ScheduleTools scheduleTools,
                        EmailTools emailTools) {
        this.actionAgentFactory = actionAgentFactory;
        this.scheduleTools = scheduleTools;
        this.emailTools = emailTools;
    }

    /**
     * 执行用户指令（自动识别意图并调用工具）
     */
    public String execute(String userMessage) {
        log.info("执行指令: {}", userMessage);
        ActionAgent agent = actionAgentFactory.createActionAgent();
        return agent.execute(userMessage);
    }

    /**
     * 对话（不涉及工具调用）
     */
    public String chat(String message) {
        log.info("对话: {}", message);
        ActionAgent agent = actionAgentFactory.createActionAgent();
        return agent.chat(message);
    }

    /**
     * 执行指令 - 流式输出
     */
    public void executeStream(String userMessage, OutputStream outputStream) throws Exception {
        log.info("流式执行指令: {}", userMessage);
        try {
            ActionAgent agent = actionAgentFactory.createActionAgent();
            String response = agent.execute(userMessage);

            // 快速分块输出实现流式效果
            if (response != null && !response.isEmpty()) {
                int chunkSize = 50;
                for (int i = 0; i < response.length(); i += chunkSize) {
                    if (Thread.currentThread().isInterrupted()) {
                        log.info("流式执行被中断");
                        break;
                    }
                    int end = Math.min(i + chunkSize, response.length());
                    String chunk = response.substring(i, end);
                    try {
                        outputStream.write(chunk.getBytes(StandardCharsets.UTF_8));
                        outputStream.flush();
                    } catch (Exception writeException) {
                        log.info("流式输出被中断或响应已关闭");
                        break;
                    }
                }
            }
        } catch (RuntimeException e) {
            Throwable cause = e.getCause();
            if (cause instanceof InterruptedException ||
                (cause != null && cause.getClass().getSimpleName().contains("InterruptedException")) ||
                e.getMessage() != null && e.getMessage().contains("InterruptedException")) {
                log.info("流式执行被中断(RuntimeException包装)");
                Thread.currentThread().interrupt();
            } else {
                log.error("流式执行失败(RuntimeException): {}", e.getMessage());
            }
        } catch (Exception e) {
            log.error("流式执行失败: {}", e.getMessage());
        }
    }

    /**
     * 对话 - 流式输出（不涉及工具调用）
     */
    public void chatStream(String message, OutputStream outputStream) throws Exception {
        log.info("流式对话: {}", message);
        try {
            ActionAgent agent = actionAgentFactory.createActionAgent();
            String response = agent.chat(message);

            // 快速分块输出实现流式效果
            if (response != null && !response.isEmpty()) {
                int chunkSize = 50;
                for (int i = 0; i < response.length(); i += chunkSize) {
                    if (Thread.currentThread().isInterrupted()) {
                        log.info("流式对话被中断");
                        break;
                    }
                    int end = Math.min(i + chunkSize, response.length());
                    String chunk = response.substring(i, end);
                    try {
                        outputStream.write(chunk.getBytes(StandardCharsets.UTF_8));
                        outputStream.flush();
                    } catch (Exception writeException) {
                        log.info("流式输出被中断或响应已关闭");
                        break;
                    }
                }
            }
        } catch (RuntimeException e) {
            Throwable cause = e.getCause();
            if (cause instanceof InterruptedException ||
                (cause != null && cause.getClass().getSimpleName().contains("InterruptedException")) ||
                e.getMessage() != null && e.getMessage().contains("InterruptedException")) {
                log.info("流式对话被中断(RuntimeException包装)");
                Thread.currentThread().interrupt();
            } else {
                log.error("流式对话失败(RuntimeException): {}", e.getMessage());
            }
        } catch (Exception e) {
            log.error("流式对话失败: {}", e.getMessage());
        }
    }

    /**
     * 安排面试
     */
    public String scheduleInterview(String candidateName, String timeString, String interviewer) {
        log.info("安排面试，候选人: {}，时间: {}，面试官: {}", candidateName, timeString, interviewer);
        return scheduleTools.bookInterview("default", candidateName, timeString, interviewer, "TECH");
    }

    /**
     * 发送Offer邮件
     */
    public String sendOfferEmail(String candidateName, String salary) {
        log.info("发送Offer邮件，候选人: {}，薪资: {}", candidateName, salary);
        return emailTools.sendOfferEmail("default", candidateName, salary);
    }

    /**
     * 发送拒绝邮件
     */
    public String sendRejectionEmail(String candidateName) {
        log.info("发送拒绝邮件，候选人: {}", candidateName);
        return emailTools.sendRejectionEmail("default", candidateName);
    }
}
