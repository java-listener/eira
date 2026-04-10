package lhr.eira.common.dto.common;

import lombok.Data;

/**
 * 聊天消息 DTO
 */
@Data
public class ChatMessageDTO {
    /** 会话ID */
    private String sessionId;

    /** 消息类型：USER / AI / SYSTEM */
    private String type;

    /** 消息内容 */
    private String content;

    /** 工具调用名称（如有） */
    private String toolName;

    /** 工具调用结果（如有） */
    private String toolResult;

    /** 时间戳 */
    private Long timestamp;
}
