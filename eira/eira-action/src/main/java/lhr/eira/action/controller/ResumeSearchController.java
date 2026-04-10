package lhr.eira.action.controller;

import lhr.eira.infrastructure.tools.ResumeSearchTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 简历智能搜索 REST 接口
 * 直接调用 ResumeSearchTools，返回结构化 JSON
 */
@RestController
@RequestMapping("/api/action/resume")
public class ResumeSearchController {

    private static final Logger log = LoggerFactory.getLogger(ResumeSearchController.class);

    private final ResumeSearchTools resumeSearchTools;

    public ResumeSearchController(ResumeSearchTools resumeSearchTools) {
        this.resumeSearchTools = resumeSearchTools;
    }

    /**
     * 智能搜索简历
     * POST /api/action/resume/search
     */
    @PostMapping("/search")
    public ResponseEntity<Map<String, Object>> search(@RequestBody String query) {
        log.info("收到智能搜索请求: {}", query);

        try {
            // 调用返回 JSON 的版本
            String jsonResult = resumeSearchTools.searchResumeJson(query.trim());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", jsonResult);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("智能搜索失败", e);
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * 获取候选人详情
     * GET /api/action/resume/detail?name=xxx
     */
    @GetMapping("/detail")
    public ResponseEntity<Map<String, Object>> detail(@RequestParam("name") String name) {
        log.info("查询候选人详情: {}", name);

        try {
            String result = resumeSearchTools.getResumeDetail(name);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("result", result);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("查询详情失败", e);
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}
