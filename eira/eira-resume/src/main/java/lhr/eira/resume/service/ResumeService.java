package lhr.eira.resume.service;

import lhr.eira.common.dto.candidate.CandidateDTO;
import lhr.eira.infrastructure.entity.Candidate;
import lhr.eira.infrastructure.service.CandidateService;
import lhr.eira.infrastructure.service.InterviewService;
import lhr.eira.infrastructure.service.OssService;
import lhr.eira.resume.ai.ResumeParsingAI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/**
 * 简历处理服务
 * 功能：简历上传、处理、存储的完整流程编排
 * 使用 DeepSeek AI 进行信息提取
 */
@Service
public class ResumeService {

    private static final Logger log = LoggerFactory.getLogger(ResumeService.class);

    private final DocumentParserService documentParser;
    private final OssService ossService;
    private final CandidateService candidateService;
    private final InterviewService interviewService;
    private final EmbeddingService embeddingService;
    private final ResumeParsingAI resumeParsingAI;

    public ResumeService(DocumentParserService documentParser,
                        OssService ossService,
                        CandidateService candidateService,
                        InterviewService interviewService,
                        EmbeddingService embeddingService,
                        ResumeParsingAI resumeParsingAI) {
        this.documentParser = documentParser;
        this.ossService = ossService;
        this.candidateService = candidateService;
        this.interviewService = interviewService;
        this.embeddingService = embeddingService;
        this.resumeParsingAI = resumeParsingAI;
    }

    /**
     * 上传结果封装
     */
    public static class UploadResult {
        public String message;
        public Long candidateId;
        public String candidateName;

        public UploadResult(String message, Long candidateId, String candidateName) {
            this.message = message;
            this.candidateId = candidateId;
            this.candidateName = candidateName;
        }
    }

    /**
     * 上传并处理简历
     * 流程：解析文档 -> DeepSeek AI提取结构化信息 -> 上传OSS -> 存入数据库 -> 向量化存储
     */
    public UploadResult uploadAndProcess(MultipartFile file, String candidateName) {
        long startTime = System.currentTimeMillis();

        try {
            // 步骤 1: 解析文档（段落 + 表格全部解析）
            String filename = file.getOriginalFilename();
            log.info("开始解析简历文件: {}", filename);
            String rawText = documentParser.parse(file);
            String cleanText = documentParser.cleanText(rawText);

            // 检查是否是扫描件
            if (cleanText == null || cleanText.trim().isEmpty() || cleanText.contains("[PDF扫描件")) {
                throw new RuntimeException("简历文本为空或为扫描件，无法解析");
            }

            log.info("文档解析完成，文本长度: {} 字符", cleanText.length());

            // 步骤 2: 把完整内容（文件名+文档内容）给 DeepSeek AI，让它自己提取姓名等信息
            log.info("开始使用 DeepSeek AI 提取简历结构化信息");
            CandidateDTO aiProfile = resumeParsingAI.parse(cleanText, filename);

            log.info("DeepSeek AI 结构化信息提取完成，姓名: {}, 电话: {}, 学历: {}, 工作年限: {}",
                    aiProfile.getName(), aiProfile.getPhone(), aiProfile.getEducation(), aiProfile.getExperienceYears());

            // 步骤 3: 上传 OSS
            log.info("开始上传文件到 OSS");
            String fileUrl = ossService.uploadResume(file, null);
            log.info("文件上传完成，URL: {}", fileUrl);

            // 步骤 4: 存入数据库
            String finalName = (candidateName != null && !candidateName.isEmpty()) ? candidateName :
                    ((aiProfile.getName() != null && !"未知".equals(aiProfile.getName())) ? aiProfile.getName() : "未命名");

            // 检查候选人是否已存在
            Candidate existingCandidate = candidateService.getByName(finalName);
            if (existingCandidate != null) {
                log.info("候选人已存在，姓名: {}，ID: {}，开始更新简历", finalName, existingCandidate.getId());
                existingCandidate.setPhone(aiProfile.getPhone());
                existingCandidate.setEmail(aiProfile.getEmail());
                existingCandidate.setExperienceYears(aiProfile.getExperienceYears());
                existingCandidate.setEducation(aiProfile.getEducation());
                existingCandidate.setSkills(aiProfile.getSkills());
                existingCandidate.setRawResumeText(cleanText);
                existingCandidate.setResumeFilePath(fileUrl);
                existingCandidate.setStatus("NEW");
                candidateService.updateById(existingCandidate);

                Long candidateId = existingCandidate.getId();
                log.info("候选人简历已更新，ID: {}", candidateId);

                embeddingService.embedCandidate(existingCandidate);

                long costTime = System.currentTimeMillis() - startTime;
                log.info("简历更新完成，耗时: {}ms，候选人ID: {}", costTime, candidateId);
                return new UploadResult(String.format("简历已更新 (ID: %d)", candidateId), candidateId, finalName);
            }

            // 创建新候选人
            Candidate candidate = new Candidate();
            candidate.setName(finalName);
            candidate.setPhone(aiProfile.getPhone());
            candidate.setEmail(aiProfile.getEmail());
            candidate.setExperienceYears(aiProfile.getExperienceYears());
            candidate.setEducation(aiProfile.getEducation());
            candidate.setSkills(aiProfile.getSkills());
            candidate.setRawResumeText(cleanText);
            candidate.setResumeFilePath(fileUrl);
            candidate.setStatus("NEW");

            boolean saved = candidateService.save(candidate);
            if (!saved) {
                throw new RuntimeException("保存候选人信息失败");
            }

            Long candidateId = candidate.getId();
            log.info("候选人信息已保存，ID: {}", candidateId);

            // 步骤 5: 向量化存储
            log.info("开始向量化存储");
            embeddingService.embedCandidate(candidate);
            log.info("向量化存储完成");

            long costTime = System.currentTimeMillis() - startTime;
            log.info("简历处理完成，耗时: {}ms，候选人ID: {}", costTime, candidateId);

            return new UploadResult(
                    String.format("简历上传成功，已入库 (ID: %d)", candidateId),
                    candidateId,
                    finalName
            );

        } catch (IllegalArgumentException e) {
            log.error("参数错误: {}", e.getMessage());
            throw new RuntimeException("参数错误: " + e.getMessage());

        } catch (Exception e) {
            log.error("简历处理失败", e);
            throw new RuntimeException("简历处理失败: " + e.getMessage(), e);
        }
    }

    /**
     * 语义搜索简历
     */
    public List<String> semanticSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            throw new IllegalArgumentException("查询文本不能为空");
        }

        log.info("开始语义搜索，查询: {}", query);
        return embeddingService.semanticSearch(query, 5);
    }

    /**
     * 语义搜索（带相似度分数）
     */
    public List<EmbeddingService.SearchResult> semanticSearchWithScore(String query) {
        if (query == null || query.trim().isEmpty()) {
            throw new IllegalArgumentException("查询文本不能为空");
        }

        log.info("开始语义搜索(带分数)，查询: {}", query);
        return embeddingService.semanticSearchWithScore(query, 5);
    }

    /**
     * 语义搜索（返回完整候选人信息）
     * 纯向量语义检索：根据自然语言描述，通过向量数据库检索最匹配的简历
     */
    public List<CandidateSearchResult> semanticSearchWithCandidates(String query, int topK) {
        if (query == null || query.trim().isEmpty()) {
            throw new IllegalArgumentException("查询文本不能为空");
        }

        String cleanQuery = query.trim();
        log.info("开始向量语义搜索，查询: {}", cleanQuery);

        // 向量语义搜索
        int vectorTopK = Math.max(topK, 5);
        List<EmbeddingService.SearchResult> searchResults = embeddingService.semanticSearchWithScore(cleanQuery, vectorTopK);

        List<CandidateSearchResult> results = new ArrayList<>();

        for (EmbeddingService.SearchResult result : searchResults) {
            Long candidateId = null;
            if (result.candidateId() != null) {
                try {
                    candidateId = Long.parseLong(result.candidateId());
                } catch (NumberFormatException e) {
                    log.warn("无效的candidateId: {}", result.candidateId());
                    continue;
                }
            }

            if (candidateId == null) {
                continue;
            }

            Candidate candidate = candidateService.getById(candidateId);
            if (candidate == null) {
                log.debug("候选人不存在或已删除，candidateId: {}", candidateId);
                continue;
            }

            // 使用向量相似度分数
            double score = result.score();
            log.info("向量匹配: name={}, score={}", candidate.getName(), score);

            results.add(toCandidateSearchResult(candidate, score));
        }

        // 按分数降序排序
        results.sort((a, b) -> Double.compare(b.score(), a.score()));

        // 截取 topK
        if (results.size() > topK) {
            results = results.subList(0, topK);
        }

        log.info("搜索完成，返回 {} 条结果", results.size());
        return results;
    }

    /**
     * 将 Candidate 转换为 CandidateSearchResult
     */
    private CandidateSearchResult toCandidateSearchResult(Candidate candidate, double score) {
        return new CandidateSearchResult(
                candidate.getId(),
                candidate.getName(),
                candidate.getPhone(),
                candidate.getEmail(),
                candidate.getEducation(),
                candidate.getSkills(),
                candidate.getExperienceYears(),
                candidate.getStatus(),
                score
        );
    }

    /**
     * 语义搜索（返回完整候选人信息）- 默认 topK=5
     */
    public List<CandidateSearchResult> semanticSearchWithCandidates(String query) {
        return semanticSearchWithCandidates(query, 5);
    }

    /**
     * 候选人搜索结果封装
     * 包含完整的候选人结构化信息，解决前端从文本提取姓名的不可靠问题
     */
    public record CandidateSearchResult(
            Long candidateId,
            String name,
            String phone,
            String email,
            String education,
            String skills,
            Integer experienceYears,
            String status,
            double score
    ) {
        @Override
        public String toString() {
            return String.format("CandidateSearchResult{name='%s', education='%s', score=%.4f}", name, education, score);
        }
    }

    /**
     * 获取候选人详情
     */
    public Candidate getCandidate(Long candidateId) {
        return candidateService.getById(candidateId);
    }

    /**
     * 更新候选人状态
     */
    public void updateStatus(Long candidateId, String status) {
        Candidate candidate = candidateService.getById(candidateId);
        if (candidate != null) {
            candidate.setStatus(status);
            candidateService.updateById(candidate);
            log.info("候选人状态更新，ID: {}, 新状态: {}", candidateId, status);
        }
    }

    /**
     * 删除简历
     * 同时删除：
     * 1. 候选人的面试记录
     * 2. 向量数据库中的向量数据
     * 3. 数据库中的候选人记录
     */
    public void deleteResume(Long candidateId) {
        log.info("开始删除候选人，ID: {}", candidateId);

        // 1. 删除该候选人的所有面试记录
        try {
            List<?> interviews = interviewService.getByCandidateId(candidateId);
            if (interviews != null && !interviews.isEmpty()) {
                for (Object interview : interviews) {
                    // 通过反射获取 id
                    Long interviewId = getInterviewId(interview);
                    if (interviewId != null) {
                        interviewService.deleteById(interviewId);
                    }
                }
                log.info("已删除候选人 {} 的 {} 条面试记录", candidateId, interviews.size());
            }
        } catch (Exception e) {
            log.warn("删除面试记录失败，候选人ID: {}, 错误: {}", candidateId, e.getMessage());
        }

        // 2. 删除向量数据
        try {
            embeddingService.deleteByCandidateId(candidateId.toString());
            log.info("已删除候选人 {} 的向量数据", candidateId);
        } catch (Exception e) {
            log.warn("删除向量数据失败，候选人ID: {}, 错误: {}", candidateId, e.getMessage());
        }

        // 3. 删除候选人记录
        try {
            boolean deleted = candidateService.deleteById(candidateId);
            if (deleted) {
                log.info("候选人已删除，ID: {}", candidateId);
            } else {
                // 可能已经删除或不存在，静默处理
                log.info("候选人可能已删除或不存在，ID: {}", candidateId);
            }
        } catch (Exception e) {
            log.warn("删除候选人失败，ID: {}, 错误: {}", candidateId, e.getMessage());
        }
    }

    /**
     * 通过反射获取 interview 的 id
     */
    private Long getInterviewId(Object interview) {
        try {
            return (Long) interview.getClass().getMethod("getId").invoke(interview);
        } catch (Exception e) {
            return null;
        }
    }
}
