package lhr.eira.interview.service;

import lhr.eira.infrastructure.entity.Candidate;
import lhr.eira.infrastructure.service.CandidateService;
import lhr.eira.interview.ai.InterviewCopilotAgent;
import lhr.eira.interview.ai.InterviewCopilotAgentFactory;
import lhr.eira.interview.dto.InterviewQuestionsDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 面试题服务
 * 根据【职位 JD】和【候选人简历】的差异，自动生成针对性面试题
 */
@Service
public class InterviewQuestionService {

    private static final Logger log = LoggerFactory.getLogger(InterviewQuestionService.class);

    private final InterviewCopilotAgentFactory interviewCopilotAgentFactory;
    private final CandidateService candidateService;

    public InterviewQuestionService(InterviewCopilotAgentFactory interviewCopilotAgentFactory,
                                   CandidateService candidateService) {
        this.interviewCopilotAgentFactory = interviewCopilotAgentFactory;
        this.candidateService = candidateService;
    }

    /**
     * 为候选人生成面试题
     * AI 根据简历内容自动生成针对性面试题
     *
     * @param candidateId 候选人ID
     * @return 针对该候选人的面试题
     */
    public InterviewQuestionsDTO generateQuestions(Long candidateId) {
        log.info("开始为候选人 {} 生成面试题", candidateId);

        // 1. 获取候选人信息
        Candidate candidate = candidateService.getById(candidateId);
        if (candidate == null) {
            throw new RuntimeException("候选人不存在，ID: " + candidateId);
        }

        // 2. 获取简历文本
        String resumeText = candidate.getRawResumeText();
        if (resumeText == null || resumeText.trim().isEmpty()) {
            throw new RuntimeException("候选人简历文本为空");
        }

        // 3. AI 自己从简历推断岗位并生成面试题
        InterviewCopilotAgent agent = interviewCopilotAgentFactory.create();
        String questions = agent.generateQuestions(resumeText);

        // 4. 构建返回结果
        return InterviewQuestionsDTO.builder()
                .candidateId(candidateId)
                .candidateName(candidate.getName())
                .suggestion(questions)
                .build();
    }

    /**
     * 分析候选人优缺点
     *
     * @param candidateId 候选人ID
     * @param interviewNotes 面试记录（可选）
     * @return 优缺点分析
     */
    public String analyzeProsCons(Long candidateId, String interviewNotes) {
        log.info("开始分析候选人 {} 的优缺点", candidateId);

        Candidate candidate = candidateService.getById(candidateId);
        if (candidate == null) {
            throw new RuntimeException("候选人不存在，ID: " + candidateId);
        }

        String resumeText = candidate.getRawResumeText();
        if (resumeText == null || resumeText.trim().isEmpty()) {
            throw new RuntimeException("候选人简历文本为空");
        }

        InterviewCopilotAgent agent = interviewCopilotAgentFactory.create();
        return agent.analyzeProsCons(resumeText, interviewNotes);
    }
}
