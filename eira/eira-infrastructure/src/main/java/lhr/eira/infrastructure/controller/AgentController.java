package lhr.eira.infrastructure.controller;

import lhr.eira.infrastructure.ai.RecruitmentAgentFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final RecruitmentAgentFactory agentFactory;

    /**
     * 核心对话接口（带会话记忆）
     */
    @PostMapping("/chat")
    public String chat(@RequestParam String sessionId, @RequestBody String message) {
        return agentFactory.chat(sessionId, message);
    }

    /**
     * 清除会话记忆
     */
    @DeleteMapping("/memory/{sessionId}")
    public String clearMemory(@PathVariable String sessionId) {
        agentFactory.clearMemory(sessionId);
        return "记忆已清除";
    }
}
