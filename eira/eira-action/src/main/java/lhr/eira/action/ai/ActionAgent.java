package lhr.eira.action.ai;

/**
 * Action 执行 Agent 接口 - 智能执行中心
 * 使用 AiServices.builder() + @Tools 注解构建，实现自动意图识别和工具调用
 *
 * 注意：LangChain4j 1.0.1-beta6 版本中 @AiService 注解可能不可用，
 * 因此这里定义为普通接口，由 ActionAgentFactory 使用 AiServices.builder() 构建
 */
public interface ActionAgent {

    /**
     * 执行用户指令
     * AI 自动识别意图并调用相应工具
     */
    String execute(String userMessage);

    /**
     * 对话（不涉及工具调用）
     */
    String chat(String userMessage);
}
