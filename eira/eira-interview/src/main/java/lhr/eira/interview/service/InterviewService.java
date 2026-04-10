package lhr.eira.interview.service;

import lhr.eira.infrastructure.entity.Interview;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 面试管理服务
 * 封装面试相关的业务逻辑
 */
@Service
public class InterviewService {

    private static final Logger log = LoggerFactory.getLogger(InterviewService.class);
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final lhr.eira.infrastructure.service.InterviewService interviewService;
    private final InterviewQuestionService interviewQuestionService;
    private final InterviewChatService interviewChatService;

    public InterviewService(lhr.eira.infrastructure.service.InterviewService interviewService,
                          InterviewQuestionService interviewQuestionService,
                          InterviewChatService interviewChatService) {
        this.interviewService = interviewService;
        this.interviewQuestionService = interviewQuestionService;
        this.interviewChatService = interviewChatService;
    }

    /**
     * 创建面试记录
     */
    public Interview createInterview(Long candidateId, String interviewerName,
                                   String interviewTime, String notes) {
        Interview interview = new Interview();
        interview.setCandidateId(candidateId);
        interview.setInterviewerName(interviewerName);
        interview.setInterviewTime(LocalDateTime.parse(interviewTime, FORMATTER));
        interview.setInterviewNotes(notes);
        interview.setStatus("SCHEDULED");

        boolean saved = interviewService.save(interview);
        if (!saved) {
            throw new RuntimeException("创建面试记录失败");
        }

        log.info("创建面试记录成功，ID: {}", interview.getId());
        return interview;
    }

    /**
     * 获取候选人的面试记录
     */
    public List<Interview> getByCandidateId(Long candidateId) {
        return interviewService.getByCandidateId(candidateId);
    }

    /**
     * 获取面试记录
     */
    public Interview getById(Long interviewId) {
        return interviewService.getById(interviewId);
    }

    /**
     * 更新面试状态
     */
    public void updateStatus(Long interviewId, String status) {
        Interview interview = interviewService.getById(interviewId);
        if (interview != null) {
            interview.setStatus(status);
            interviewService.updateById(interview);
            log.info("更新面试状态，ID: {}，状态: {}", interviewId, status);
        }
    }

    /**
     * 记录面试备注
     */
    public void updateNotes(Long interviewId, String notes) {
        Interview interview = interviewService.getById(interviewId);
        if (interview != null) {
            interview.setInterviewNotes(notes);
            interviewService.updateById(interview);
            log.info("更新面试备注，ID: {}", interviewId);
        }
    }

    /**
     * 为候选人生成面试题
     */
    public lhr.eira.interview.dto.InterviewQuestionsDTO generateQuestions(Long candidateId) {
        return interviewQuestionService.generateQuestions(candidateId);
    }

    /**
     * 面试对话
     */
    public String chat(Long candidateId, String message) {
        return interviewChatService.chat(candidateId, message);
    }

    /**
     * 面试对话 - 流式输出
     */
    public void chatStream(Long candidateId, String message, OutputStream outputStream) throws Exception {
        interviewChatService.chatStream(candidateId, message, outputStream);
    }
}
