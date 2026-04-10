package lhr.eira.common.dto.interview;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 对话消息 DTO
 */
@Data
public class InterviewChatDTO {
    /** 会话ID */
    private String sessionId;

    /** 消息类型：USER / AI */
    private String messageType;

    /** 消息内容 */
    private String content;

    /** 消息时间 */
    private LocalDateTime timestamp;

    /** 工具调用结果（如有） */
    private String toolResult;
}
