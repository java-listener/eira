package lhr.eira.infrastructure.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lhr.eira.infrastructure.entity.Interview;
import lhr.eira.infrastructure.mapper.InterviewMapper;
import lhr.eira.infrastructure.service.InterviewService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 面试服务实现类
 */
@Service
public class InterviewServiceImpl extends ServiceImpl<InterviewMapper, Interview> implements InterviewService {

    @Override
    public boolean save(Interview interview) {
        if (interview.getStatus() == null || interview.getStatus().isEmpty()) {
            interview.setStatus("SCHEDULED");
        }
        if (interview.getOfferSent() == null) {
            interview.setOfferSent(0);
        }
        return super.save(interview);
    }

    @Override
    public boolean updateById(Interview interview) {
        return super.updateById(interview);
    }

    @Override
    public Interview getById(Long id) {
        return super.getById(id);
    }

    @Override
    public List<Interview> getByCandidateId(Long candidateId) {
        return this.lambdaQuery()
                .eq(Interview::getCandidateId, candidateId)
                .orderByDesc(Interview::getInterviewTime)
                .list();
    }

    @Override
    public void scheduleInterview(Long candidateId, String time, String interviewer, String type) {
        Interview interview = new Interview();
        interview.setCandidateId(candidateId);
        interview.setInterviewTime(parseTime(time));
        interview.setInterviewerName(interviewer);
        interview.setInterviewType(type);
        interview.setStatus("SCHEDULED");
        interview.setOfferSent(0);
        super.save(interview);
    }

    @Override
    public void sendOffer(Long candidateId, String salary) {
        // 查找该候选人的已完成面试
        Interview interview = this.lambdaQuery()
                .eq(Interview::getCandidateId, candidateId)
                .eq(Interview::getStatus, "COMPLETED")
                .orderByDesc(Interview::getInterviewTime)
                .last("LIMIT 1")
                .one();

        if (interview != null) {
            interview.setOfferSalary(salary);
            interview.setOfferSent(1);
            interview.setStatus("OFFERED");
            super.updateById(interview);
        }
    }

    @Override
    public void completeInterview(Long id, String notes, String aiSuggestions) {
        Interview interview = super.getById(id);
        if (interview != null) {
            interview.setInterviewNotes(notes);
            interview.setAiSuggestions(aiSuggestions);
            interview.setStatus("COMPLETED");
            super.updateById(interview);
        }
    }

    @Override
    public void cancelInterview(Long id) {
        Interview interview = super.getById(id);
        if (interview != null) {
            interview.setStatus("CANCELLED");
            super.updateById(interview);
        }
    }

    @Override
    public Interview getLatestInterview(Long candidateId) {
        return this.lambdaQuery()
                .eq(Interview::getCandidateId, candidateId)
                .orderByDesc(Interview::getInterviewTime)
                .last("LIMIT 1")
                .one();
    }

    @Override
    public List<Interview> listByStatus(String status) {
        return this.lambdaQuery()
                .eq(Interview::getStatus, status)
                .orderByDesc(Interview::getInterviewTime)
                .list();
    }

    @Override
    public boolean deleteById(Long id) {
        // 逻辑删除
        return super.removeById(id);
    }

    /**
     * 解析时间字符串
     */
    private LocalDateTime parseTime(String timeString) {
        try {
            // 尝试多种时间格式
            String[] patterns = {
                    "yyyy-MM-dd HH:mm:ss",
                    "yyyy-MM-dd HH:mm",
                    "yyyy-MM-dd'T'HH:mm:ss",
                    "yyyy-MM-dd'T'HH:mm"
            };

            for (String pattern : patterns) {
                try {
                    return LocalDateTime.parse(timeString, DateTimeFormatter.ofPattern(pattern));
                } catch (Exception ignored) {
                }
            }

            // 如果都失败，使用当前时间
            return LocalDateTime.now();
        } catch (Exception e) {
            return LocalDateTime.now();
        }
    }
}
