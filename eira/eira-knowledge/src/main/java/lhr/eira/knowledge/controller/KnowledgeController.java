package lhr.eira.knowledge.controller;

import lhr.eira.knowledge.service.KnowledgeService;
import lhr.eira.knowledge.service.QueryRouter;
import lhr.eira.knowledge.service.RagQueryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 知识库 REST 接口
 */
@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeController.class);

    private final KnowledgeService knowledgeService;
    private final QueryRouter queryRouter;
    private final RagQueryService ragQueryService;

    public KnowledgeController(KnowledgeService knowledgeService,
                              QueryRouter queryRouter,
                              RagQueryService ragQueryService) {
        this.knowledgeService = knowledgeService;
        this.queryRouter = queryRouter;
        this.ragQueryService = ragQueryService;
    }

    /**
     * 上传文档
     * POST /api/knowledge/upload
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam(value = "docType", defaultValue = "PROCEDURE") String docType,
            @RequestParam(value = "summary", required = false) String summary) {

        log.info("收到上传文档请求: {}", title);

        try {
            KnowledgeService.DocMetadata document = knowledgeService.uploadDocument(
                    file, title, docType, summary);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "文档上传成功");
            response.put("data", document);

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            log.error("文档上传失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 知识问答
     * GET /api/knowledge/qa
     */
    @GetMapping("/qa")
    public ResponseEntity<Map<String, Object>> query(
            @RequestParam("question") String question) {

        log.info("收到知识问答请求: {}", question);

        try {
            // 路由识别
            QueryRouter.QueryType queryType = queryRouter.classify(question);
            String routingInfo = queryRouter.getRoutingExplanation(queryType);

            log.info("查询类型: {}", routingInfo);

            String answer;
            if (queryType == QueryRouter.QueryType.SEARCH_KNOWLEDGE) {
                // 知识库检索
                answer = knowledgeService.query(question);
            } else if (queryType == QueryRouter.QueryType.SEARCH_CANDIDATE) {
                // 简历检索（返回提示）
                answer = "这是一个候选人查询，请使用简历搜索功能：GET /api/resume/search?query=" + question;
            } else {
                // 通用对话
                answer = ragQueryService.query(question);
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("question", question);
            response.put("answer", answer);
            response.put("queryType", queryType.name());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("知识问答失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 知识问答 - 流式响应
     * GET /api/knowledge/qa/stream
     */
    @GetMapping(value = "/qa/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> queryStream(@RequestParam("question") String question) {
        log.info("收到流式知识问答请求: {}", question);

        try {
            // 路由识别
            QueryRouter.QueryType queryType = queryRouter.classify(question);
            String routingInfo = queryRouter.getRoutingExplanation(queryType);
            log.info("查询类型: {}", routingInfo);

            if (queryType == QueryRouter.QueryType.SEARCH_CANDIDATE) {
                return Flux.just("这是一个候选人查询，请使用简历搜索功能");
            }

            // 获取完整回答
            String answer = ragQueryService.queryFull(question);

            // 分块返回实现流式效果
            return Flux.create(emitter -> {
                try {
                    int chunkSize = 50;
                    for (int i = 0; i < answer.length(); i += chunkSize) {
                        int end = Math.min(i + chunkSize, answer.length());
                        String chunk = answer.substring(i, end);
                        emitter.next(chunk);
                    }
                    emitter.complete();
                } catch (Exception e) {
                    emitter.error(e);
                }
            });
        } catch (Exception e) {
            log.error("知识问答失败", e);
            return Flux.just("ERROR: " + e.getMessage());
        }
    }

    /**
     * 获取文档详情
     * GET /api/knowledge/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Long id) {
        try {
            KnowledgeService.DocMetadata document = knowledgeService.getById(id);

            if (document == null) {
                return notFoundResponse("文档不存在");
            }

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", document);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("获取文档失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 获取文档列表
     * GET /api/knowledge/list
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> getAll() {
        try {
            List<KnowledgeService.DocMetadata> documents = knowledgeService.getAll();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", documents);
            response.put("count", documents.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("获取文档列表失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 按类型获取文档
     * GET /api/knowledge/type/{docType}
     */
    @GetMapping("/type/{docType}")
    public ResponseEntity<Map<String, Object>> getByType(@PathVariable String docType) {
        try {
            List<KnowledgeService.DocMetadata> documents = knowledgeService.getByType(docType);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", documents);
            response.put("count", documents.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("获取文档列表失败", e);
            return errorResponse(e.getMessage());
        }
    }

    /**
     * 删除文档
     * DELETE /api/knowledge/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        log.info("删除文档，ID: {}", id);

        try {
            knowledgeService.delete(id);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "文档删除成功");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("删除文档失败", e);
            return errorResponse(e.getMessage());
        }
    }

    private ResponseEntity<Map<String, Object>> errorResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return ResponseEntity.status(500).body(response);
    }

    private ResponseEntity<Map<String, Object>> notFoundResponse(String message) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", message);
        return ResponseEntity.status(404).body(response);
    }
}
