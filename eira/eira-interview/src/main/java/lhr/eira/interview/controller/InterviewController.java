package lhr.eira.interview.controller;

import lhr.eira.interview.dto.InterviewQuestionsDTO;
import lhr.eira.interview.service.InterviewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 面试管理 REST 接口
 */
@RestController
@RequestMapping("/api/interview")
public class InterviewController {

    private static final Logger log = LoggerFactory.getLogger(InterviewController.class);

    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    /**
     * 生成面试题
     * POST /api/interview/generate
     * AI 根据候选人简历内容自动生成面试题
     */
    @PostMapping("/generate")
    public ResponseEntity<Map<String, Object>> generateQuestions(
            @RequestParam("candidateId") Long candidateId) {

        log.info("收到生成面试题请求，候选人ID: {}", candidateId);

        try {
            InterviewQuestionsDTO questions = interviewService.generateQuestions(candidateId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", questions);

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            log.error("生成面试题失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 面试对话 - 流式响应
     * POST /api/interview/chat/stream
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> chatStream(
            @RequestParam("candidateId") Long candidateId,
            @RequestBody Map<String, String> request) {

        String message = request.get("message");
        log.info("收到流式面试对话请求，候选人ID: {}, 消息长度: {}", candidateId, message != null ? message.length() : 0);

        try {
            String response = interviewService.chat(candidateId, message);

            // 分块返回实现流式效果
            return Flux.create(emitter -> {
                try {
                    int chunkSize = 50;
                    for (int i = 0; i < response.length(); i += chunkSize) {
                        int end = Math.min(i + chunkSize, response.length());
                        String chunk = response.substring(i, end);
                        emitter.next(chunk);
                    }
                    emitter.complete();
                } catch (Exception e) {
                    emitter.error(e);
                }
            });
        } catch (Exception e) {
            log.error("面试对话失败", e);
            return Flux.just("ERROR: " + e.getMessage());
        }
    }

    /**
     * 面试对话 - 同步响应（保留）
     * POST /api/interview/chat
     */
    @PostMapping("/chat")
    public ResponseEntity<Map<String, Object>> chat(
            @RequestParam("candidateId") Long candidateId,
            @RequestBody Map<String, String> request) {

        String message = request.get("message");
        log.info("收到面试对话请求，候选人ID: {}, 消息长度: {}", candidateId, message != null ? message.length() : 0);

        try {
            String response = interviewService.chat(candidateId, message);

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", response);

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            log.error("面试对话失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 创建面试记录
     * POST /api/interview/schedule
     */
    @PostMapping("/schedule")
    public ResponseEntity<Map<String, Object>> scheduleInterview(
            @RequestParam("candidateId") Long candidateId,
            @RequestParam("interviewerName") String interviewerName,
            @RequestParam("interviewTime") String interviewTime,
            @RequestParam(value = "notes", required = false) String notes) {

        log.info("收到创建面试记录请求，候选人ID: {}", candidateId);

        try {
            var interview = interviewService.createInterview(
                    candidateId, interviewerName, interviewTime, notes);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "面试记录创建成功");
            response.put("data", interview);

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            log.error("创建面试记录失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 获取候选人的面试记录列表
     * GET /api/interview/candidate/{candidateId}
     */
    @GetMapping("/candidate/{candidateId}")
    public ResponseEntity<Map<String, Object>> getByCandidate(
            @PathVariable Long candidateId) {

        try {
            List<?> interviews = interviewService.getByCandidateId(candidateId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", interviews);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("获取面试记录失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 更新面试状态
     * PUT /api/interview/{id}/status
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> updateStatus(
            @PathVariable Long id,
            @RequestParam("status") String status) {

        log.info("更新面试状态，ID: {}，状态: {}", id, status);

        try {
            interviewService.updateStatus(id, status);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "状态更新成功");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("更新面试状态失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 更新面试备注
     * PUT /api/interview/{id}/notes
     */
    @PutMapping("/{id}/notes")
    public ResponseEntity<Map<String, Object>> updateNotes(
            @PathVariable Long id,
            @RequestParam("notes") String notes) {

        log.info("更新面试备注，ID: {}", id);

        try {
            interviewService.updateNotes(id, notes);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "备注更新成功");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("更新面试备注失败", e);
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
