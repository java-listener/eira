package lhr.eira.infrastructure.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lhr.eira.infrastructure.entity.Candidate;
import lhr.eira.infrastructure.mapper.CandidateMapper;
import lhr.eira.infrastructure.service.CandidateService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 候选人服务实现类
 */
@Service
public class CandidateServiceImpl extends ServiceImpl<CandidateMapper, Candidate> implements CandidateService {

    @Override
    public boolean save(Candidate candidate) {
        if (candidate.getStatus() == null || candidate.getStatus().isEmpty()) {
            candidate.setStatus("NEW");
        }
        return super.save(candidate);
    }

    @Override
    public boolean updateById(Candidate candidate) {
        return super.updateById(candidate);
    }

    @Override
    public Candidate getById(Long id) {
        return super.getById(id);
    }

    @Override
    public List<Candidate> list() {
        return super.list();
    }

    @Override
    public Candidate getByName(String name) {
        return this.lambdaQuery()
                .eq(Candidate::getName, name)
                .one();
    }

    @Override
    public void updateInterviewQuestions(Long id, String questionsJson) {
        Candidate candidate = super.getById(id);
        if (candidate != null) {
            candidate.setResumeInterviewQuestions(questionsJson);
            super.updateById(candidate);
        }
    }

    @Override
    public void updateAiAnalysis(Long id, String analysisJson) {
        Candidate candidate = super.getById(id);
        if (candidate != null) {
            candidate.setResumeAiAnalysis(analysisJson);
            super.updateById(candidate);
        }
    }

    @Override
    public void updateResumeFilePath(Long id, String filePath) {
        Candidate candidate = super.getById(id);
        if (candidate != null) {
            candidate.setResumeFilePath(filePath);
            super.updateById(candidate);
        }
    }

    @Override
    public void updateRawResumeText(Long id, String rawResumeText) {
        Candidate candidate = super.getById(id);
        if (candidate != null) {
            candidate.setRawResumeText(rawResumeText);
            super.updateById(candidate);
        }
    }

    @Override
    public void updateStatus(Long id, String status) {
        Candidate candidate = super.getById(id);
        if (candidate != null) {
            candidate.setStatus(status);
            super.updateById(candidate);
        }
    }

    @Override
    public List<Candidate> listByStatus(String status) {
        return this.lambdaQuery()
                .eq(Candidate::getStatus, status)
                .list();
    }

    @Override
    public boolean deleteById(Long id) {
        // 逻辑删除
        return super.removeById(id);
    }
}
