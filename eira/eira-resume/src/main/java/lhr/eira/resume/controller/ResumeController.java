package lhr.eira.resume.controller;

import lhr.eira.infrastructure.service.CandidateService;
import lhr.eira.resume.service.EmbeddingService;
import lhr.eira.resume.service.ResumeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 简历管理 REST 接口
 */
@RestController
@RequestMapping("/api/resume")
public class ResumeController {

    private static final Logger log = LoggerFactory.getLogger(ResumeController.class);

    private final ResumeService resumeService;
    private final EmbeddingService embeddingService;
    private final CandidateService candidateService;

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private static final List<String> ALLOWED_TYPES = List.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    public ResumeController(ResumeService resumeService,
                           EmbeddingService embeddingService,
                           CandidateService candidateService) {
        this.resumeService = resumeService;
        this.embeddingService = embeddingService;
        this.candidateService = candidateService;
    }

    /**
     * 上传并处理简历
     * POST /api/resume/upload
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadResume(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "name", required = false) String name) {

        // 参数校验
        if (file == null || file.isEmpty()) {
            return badRequest("简历文件不能为空");
        }

        // 文件大小校验
        if (file.getSize() > MAX_FILE_SIZE) {
            return badRequest("文件大小不能超过 10MB");
        }

        // 文件类型校验
        String contentType = file.getContentType();
        if (contentType != null && !ALLOWED_TYPES.contains(contentType)) {
            log.warn("上传了不支持的文件类型: {}", contentType);
            return badRequest("不支持的文件格式，请上传 PDF 或 Word 文档");
        }

        // 处理简历
        try {
            ResumeService.UploadResult result = resumeService.uploadAndProcess(file, name);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", result.message);
            response.put("candidateId", result.candidateId);
            response.put("candidateName", result.candidateName);

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            log.error("简历上传失败", e);
            return serverError("处理失败: " + e.getMessage());
        }
    }

    /**
     * 语义搜索简历
     * GET /api/resume/search?query=xxx
     * 返回完整候选人信息（姓名、电话、学历等），解决前端从文本提取姓名的不可靠问题
     */
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> search(
            @RequestParam("query") String query,
            @RequestParam(value = "topK", defaultValue = "5") int topK) {

        if (query == null || query.trim().isEmpty()) {
            return badRequest("查询文本不能为空");
        }

        if (topK <= 0 || topK > 50) {
            return badRequest("topK 必须在 1-50 之间");
        }

        try {
            List<ResumeService.CandidateSearchResult> results =
                    resumeService.semanticSearchWithCandidates(query, topK);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("query", query);
            response.put("count", results.size());
            response.put("results", results);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("搜索失败", e);
            return serverError("搜索失败: " + e.getMessage());
        }
    }

    /**
     * 获取简历详情
     * GET /api/resume/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id) {
        try {
            var candidate = resumeService.getCandidate(id);

            if (candidate == null) {
                return notFound("简历不存在");
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", candidate);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("获取简历失败，ID: {}", id, e);
            return serverError("获取失败: " + e.getMessage());
        }
    }

    /**
     * 更新候选人状态
     * PUT /api/resume/{id}/status?status=xxx
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<Map<String, Object>> updateStatus(
            @PathVariable Long id,
            @RequestParam("status") String status) {

        if (status == null || status.trim().isEmpty()) {
            return badRequest("状态不能为空");
        }

        try {
            resumeService.updateStatus(id, status);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "状态更新成功");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("更新状态失败，ID: {}", id, e);
            return serverError("更新失败: " + e.getMessage());
        }
    }

    /**
     * 获取简历列表
     * GET /api/resume/list
     * 用于 Dashboard 统计
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "100") int pageSize) {
        try {
            // 获取所有候选人用于统计
            var candidates = candidateService.list();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", candidates);
            response.put("total", candidates.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("获取简历列表失败", e);
            return serverError("获取失败: " + e.getMessage());
        }
    }

    /**
     * 删除简历
     * DELETE /api/resume/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        try {
            resumeService.deleteResume(id);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "删除成功");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("删除简历失败，ID: {}", id, e);
            return serverError("删除失败: " + e.getMessage());
        }
    }

    // ========== 私有辅助方法 ==========

    private ResponseEntity<Map<String, Object>> badRequest(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return ResponseEntity.badRequest().body(response);
    }

    private ResponseEntity<Map<String, Object>> notFound(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return ResponseEntity.status(404).body(response);
    }

    private ResponseEntity<Map<String, Object>> serverError(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return ResponseEntity.status(500).body(response);
    }
}
