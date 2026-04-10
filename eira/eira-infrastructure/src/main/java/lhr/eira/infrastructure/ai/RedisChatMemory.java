package lhr.eira.infrastructure.ai;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Redis 会话记忆管理
 * 手动管理对话历史，为 AI 提供上下文
 */
@Component
public class RedisChatMemory {

    private final RedisTemplate<String, Object> redisTemplate;
    private static final String KEY_PREFIX = "chat:memory:";
    private static final long TTL_MINUTES = 30;

    public RedisChatMemory(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 添加用户消息
     */
    public void addUserMessage(String sessionId, String text) {
        String key = KEY_PREFIX + sessionId;
        redisTemplate.opsForList().rightPush(key, "USER:" + text);
        redisTemplate.expire(key, TTL_MINUTES, TimeUnit.MINUTES);
    }

    /**
     * 添加 AI 消息
     */
    public void addAiMessage(String sessionId, String text) {
        String key = KEY_PREFIX + sessionId;
        redisTemplate.opsForList().rightPush(key, "AI:" + text);
        redisTemplate.expire(key, TTL_MINUTES, TimeUnit.MINUTES);
    }

    /**
     * 获取会话所有消息
     */
    public List<ChatMessage> getMessages(String sessionId) {
        String key = KEY_PREFIX + sessionId;
        List<Object> raw = redisTemplate.opsForList().range(key, 0, -1);
        List<ChatMessage> messages = new ArrayList<>();

        if (raw != null) {
            for (Object item : raw) {
                String msg = item.toString();
                if (msg.startsWith("USER:")) {
                    messages.add(new ChatMessage("user", msg.substring(5)));
                } else if (msg.startsWith("AI:")) {
                    messages.add(new ChatMessage("assistant", msg.substring(3)));
                }
            }
        }
        return messages;
    }

    /**
     * 清除会话记忆
     */
    public void clear(String sessionId) {
        redisTemplate.delete(KEY_PREFIX + sessionId);
    }

    /**
     * 简单的聊天消息封装
     */
    public static class ChatMessage {
        private final String role;
        private final String content;

        public ChatMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }

        public String getRole() { return role; }
        public String getContent() { return content; }
    }
}
