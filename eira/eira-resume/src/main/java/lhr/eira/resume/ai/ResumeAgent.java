package lhr.eira.resume.ai;

import dev.langchain4j.agent.tool.Tool;
import lhr.eira.common.dto.candidate.CandidateDTO;
import lhr.eira.infrastructure.entity.Candidate;
import lhr.eira.infrastructure.service.CandidateService;
import lhr.eira.resume.service.DocumentParserService;
import lhr.eira.resume.service.EmbeddingService;
import lhr.eira.infrastructure.service.OssService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 简历处理 Agent（AI 通过 Tool 完成全部流程）
 * 流程：解析文件 -> AI提取信息 -> 上传OSS -> 存入数据库 -> 向量化存储
 */
@Component
public class ResumeAgent {

    private static final Logger log = LoggerFactory.getLogger(ResumeAgent.class);

    private final DocumentParserService documentParser;
    private final OssService ossService;
    private final CandidateService candidateService;
    private final EmbeddingService embeddingService;
    private final ResumeParsingAI resumeParsingAI;

    public ResumeAgent(DocumentParserService documentParser,
                      OssService ossService,
                      CandidateService candidateService,
                      EmbeddingService embeddingService,
                      ResumeParsingAI resumeParsingAI) {
        this.documentParser = documentParser;
        this.ossService = ossService;
        this.candidateService = candidateService;
        this.embeddingService = embeddingService;
        this.resumeParsingAI = resumeParsingAI;
    }

    /**
     * 使用 DeepSeek AI 提取简历结构化信息
     */
    @Tool("使用 DeepSeek AI 从简历文本中提取结构化信息（姓名、电话、邮箱、学历，技能，工作年限）")
    public CandidateDTO extractResumeInfo(String resumeText) {
        log.info("AI 调用 Tool 提取简历信息");
        return resumeParsingAI.parse(resumeText);
    }

    /**
     * 保存候选人信息到数据库
     */
    @Tool("将候选人信息保存到 MySQL 数据库")
    public Long saveToDatabase(CandidateDTO info, String resumeText, String fileUrl) {
        log.info("AI 调用 Tool 保存到数据库");

        Candidate candidate = new Candidate();
        candidate.setName(info.getName() != null ? info.getName() : "未命名");
        candidate.setPhone(info.getPhone());
        candidate.setEmail(info.getEmail());
        candidate.setEducation(info.getEducation());
        candidate.setSkills(info.getSkills());
        candidate.setExperienceYears(info.getExperienceYears());
        candidate.setRawResumeText(resumeText);
        candidate.setResumeFilePath(fileUrl);
        candidate.setStatus("NEW");

        candidateService.save(candidate);
        log.info("候选人已保存，ID: {}", candidate.getId());
        return candidate.getId();
    }

    /**
     * 向量化存储简历
     */
    @Tool("将简历文本向量化并存储到 Redis")
    public String embedAndStore(Long candidateId, String resumeText) {
        log.info("AI 调用 Tool 向量化存储，candidateId: {}", candidateId);
        embeddingService.embedAndStore(resumeText, candidateId.toString());
        return "向量化存储完成";
    }
}
