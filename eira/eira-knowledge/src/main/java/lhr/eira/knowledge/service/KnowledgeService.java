package lhr.eira.knowledge.service;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatModel;
import lhr.eira.infrastructure.service.OssService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 知识库服务
 * 功能：
 * 1. 上传文档到向量库
 * 2. RAG 问答
 * 3. 文档管理（使用内存存储元数据）
 */
@Service
public class KnowledgeService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);

    private final DocumentParserService documentParser;
    private final RagQueryService ragQueryService;
    private final OssService ossService;
    private final ChatModel chatLanguageModel;

    // 文档元数据缓存（使用内存存储，key为文档ID）
    private final Map<Long, DocMetadata> docMetadataCache = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);

    /**
     * 文档元数据
     */
    public static class DocMetadata {
        public Long id;
        public String title;
        public String docType;
        public String summary;
        public String filePath;
        public String createdAt;

        public DocMetadata() {}

        public DocMetadata(Long id, String title, String docType, String summary, String filePath) {
            this.id = id;
            this.title = title;
            this.docType = docType;
            this.summary = summary;
            this.filePath = filePath;
            this.createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
    }

    public KnowledgeService(DocumentParserService documentParser,
                          RagQueryService ragQueryService,
                          OssService ossService,
                          ChatModel chatLanguageModel) {
        this.documentParser = documentParser;
        this.ragQueryService = ragQueryService;
        this.ossService = ossService;
        this.chatLanguageModel = chatLanguageModel;
    }

    /**
     * 上传并处理文档
     */
    public DocMetadata uploadDocument(MultipartFile file, String title,
                                     String docType, String summary) {
        log.info("上传知识库文档: {}，类型: {}", title, docType);

        try {
            // 1. 解析文档
            String content = documentParser.parse(file);
            String cleanContent = documentParser.cleanText(content);

            if (cleanContent == null || cleanContent.trim().isEmpty()) {
                throw new RuntimeException("文档内容为空");
            }

            // 2. 上传到 OSS
            String fileUrl = ossService.uploadResume(file, null);

            // 3. 生成文档ID
            Long docId = idCounter.getAndIncrement();

            // 4. 保存元数据到内存
            DocMetadata metadata = new DocMetadata(docId, title, docType, summary, fileUrl);
            docMetadataCache.put(docId, metadata);

            // 5. 存储到向量库（用于 RAG 检索）
            String vectorMetadata = String.format("[DOC_ID:%d] %s - %s", docId, title, docType);
            ragQueryService.addDocument(cleanContent, vectorMetadata);

            log.info("文档上传成功，ID: {}", docId);
            return metadata;

        } catch (Exception e) {
            log.error("文档上传失败", e);
            throw new RuntimeException("文档上传失败: " + e.getMessage(), e);
        }
    }

    /**
     * RAG 问答
     */
    public String query(String question) {
        log.info("RAG问答: {}", question);

        // 1. 检索相关文档
        List<TextSegment> relevantDocs = ragQueryService.retrieve(question);

        if (relevantDocs.isEmpty()) {
            log.info("未检索到相关文档");
            return "抱歉，知识库中还没有上传相关文档，无法回答您的问题。请先上传相关文档（如员工手册、公司制度等）后再试。";
        }

        // 2. 构建上下文
        StringBuilder contextBuilder = new StringBuilder();
        contextBuilder.append("以下是从知识库中检索到的相关文档内容：\n\n");

        for (int i = 0; i < relevantDocs.size(); i++) {
            TextSegment segment = relevantDocs.get(i);
            contextBuilder.append("--- 文档 ").append(i + 1).append(" ---\n");
            contextBuilder.append(segment.text()).append("\n\n");
        }

        // 3. 使用 AI 生成答案（直接调用，不使用 AiServices）
        String prompt = String.format("""
                你是一个专业的企业知识助手。你的职责是根据知识库中的文档内容回答用户的问题。

                重要规则：
                1. 只能基于以下检索到的文档内容进行回答
                2. 如果文档内容包含相关信息，请准确、简洁地回答
                3. 如果文档内容没有包含与问题相关的信息，请回复："抱歉，知识库中没有找到与您问题相关的内容。建议您上传相关文档后再提问，或联系 HR 部门咨询。"
                4. 不要编造或猜测答案，一切回答都必须有文档依据

                %s

                用户问题：%s

                回答：
                """, contextBuilder.toString(), question);

        try {
            String answer = chatLanguageModel.chat(prompt);
            log.info("RAG回答完成，长度: {} 字符", answer.length());
            return answer;
        } catch (Exception e) {
            log.error("AI生成答案失败", e);
            throw new RuntimeException("AI生成答案失败: " + e.getMessage(), e);
        }
    }

    /**
     * 获取所有文档
     */
    public List<DocMetadata> getAll() {
        return docMetadataCache.values().stream()
                .sorted((a, b) -> b.createdAt.compareTo(a.createdAt))
                .collect(Collectors.toList());
    }

    /**
     * 按类型获取文档
     */
    public List<DocMetadata> getByType(String docType) {
        return getAll().stream()
                .filter(doc -> docType.equals(doc.docType))
                .collect(Collectors.toList());
    }

    /**
     * 获取文档详情
     */
    public DocMetadata getById(Long id) {
        return docMetadataCache.get(id);
    }

    /**
     * 删除文档
     */
    public void delete(Long id) {
        docMetadataCache.remove(id);
        log.info("文档已删除，ID: {}", id);
    }
}
