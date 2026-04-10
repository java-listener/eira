package lhr.eira.common.constants;

/**
 * Redis Key 常量类
 */
public class RedisKeys {
    /** 聊天会话前缀 */
    public static final String CHAT_MEMORY_PREFIX = "chat:memory:";

    /** 简历向量缓存前缀 */
    public static final String RESUME_VECTOR_PREFIX = "resume:vector:";

    /** 用户会话超时时间（秒） */
    public static final long SESSION_TIMEOUT = 1800L;

    /**
     * 构建聊天会话Key
     */
    public static String chatMemoryKey(String sessionId) {
        return CHAT_MEMORY_PREFIX + sessionId;
    }
}
