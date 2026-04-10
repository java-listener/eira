package lhr.eira.action.controller;

import lhr.eira.action.service.ActionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.Map;

/**
 * 执行中心 REST 接口
 */
@RestController
@RequestMapping("/api/action")
public class ActionController {

    private static final Logger log = LoggerFactory.getLogger(ActionController.class);

    private final ActionService actionService;

    public ActionController(ActionService actionService) {
        this.actionService = actionService;
    }

    /**
     * 执行指令（自动意图识别 + 工具调用）
     * POST /api/action/execute
     */
    @PostMapping("/execute")
    public ResponseEntity<Map<String, Object>> execute(@RequestBody String message) {
        log.info("收到执行请求: {}", message);

        try {
            String result = actionService.execute(message);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", result);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("执行失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 对话（不涉及工具调用）
     * POST /api/action/chat
     */
    @PostMapping("/chat")
    public ResponseEntity<Map<String, Object>> chat(@RequestBody String message) {
        log.info("收到对话请求: {}", message);

        try {
            String result = actionService.chat(message);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", result);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("对话失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 执行指令 - 流式响应
     * POST /api/action/execute/stream
     */
    @PostMapping(value = "/execute/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> executeStream(@RequestBody String message) {
        log.info("收到流式执行请求: {}", message);

        try {
            String result = actionService.execute(message);

            // 分块返回实现流式效果
            return Flux.create(emitter -> {
                try {
                    int chunkSize = 50;
                    for (int i = 0; i < result.length(); i += chunkSize) {
                        int end = Math.min(i + chunkSize, result.length());
                        String chunk = result.substring(i, end);
                        emitter.next(chunk);
                    }
                    emitter.complete();
                } catch (Exception e) {
                    emitter.error(e);
                }
            });
        } catch (Exception e) {
            log.error("执行失败", e);
            return Flux.just("ERROR: " + e.getMessage());
        }
    }

    /**
     * 对话 - 流式响应（不涉及工具调用）
     * POST /api/action/chat/stream
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(@RequestBody String message) {
        log.info("收到流式对话请求: {}", message);

        try {
            String result = actionService.chat(message);

            // 分块返回实现流式效果
            return Flux.create(emitter -> {
                try {
                    int chunkSize = 50;
                    for (int i = 0; i < result.length(); i += chunkSize) {
                        int end = Math.min(i + chunkSize, result.length());
                        String chunk = result.substring(i, end);
                        emitter.next(chunk);
                    }
                    emitter.complete();
                } catch (Exception e) {
                    emitter.error(e);
                }
            });
        } catch (Exception e) {
            log.error("对话失败", e);
            return Flux.just("ERROR: " + e.getMessage());
        }
    }

    /**
     * 安排面试
     * POST /api/action/schedule
     */
    @PostMapping("/schedule")
    public ResponseEntity<Map<String, Object>> schedule(
            @RequestParam("candidateName") String candidateName,
            @RequestParam("timeString") String timeString,
            @RequestParam(value = "interviewer", defaultValue = "未知面试官") String interviewer) {

        log.info("收到安排面试请求，候选人: {}，时间: {}，面试官: {}", candidateName, timeString, interviewer);

        try {
            String result = actionService.scheduleInterview(candidateName, timeString, interviewer);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", result);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("安排面试失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 发送Offer邮件
     * POST /api/action/send-offer
     */
    @PostMapping("/send-offer")
    public ResponseEntity<Map<String, Object>> sendOffer(
            @RequestParam("candidateName") String candidateName,
            @RequestParam(value = "salary", defaultValue = "面议") String salary) {

        log.info("收到发送Offer请求，候选人: {}，薪资: {}", candidateName, salary);

        try {
            String result = actionService.sendOfferEmail(candidateName, salary);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", result);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("发送Offer失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 发送拒绝邮件
     * POST /api/action/send-rejection
     */
    @PostMapping("/send-rejection")
    public ResponseEntity<Map<String, Object>> sendRejection(
            @RequestParam("candidateName") String candidateName) {

        log.info("收到发送拒绝邮件请求，候选人: {}", candidateName);

        try {
            String result = actionService.sendRejectionEmail(candidateName);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", result);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("发送拒绝邮件失败", e);
            return errorResponse(e.getMessage());
        }
    }

    private ResponseEntity<Map<String, Object>> errorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return ResponseEntity.status(500).body(response);
    }
}
