package lhr.eira.infrastructure.service;

import lhr.eira.infrastructure.entity.Candidate;

import java.util.List;

/**
 * 候选人服务接口
 */
public interface CandidateService {

    /**
     * 保存候选人
     */
    boolean save(Candidate candidate);

    /**
     * 更新候选人
     */
    boolean updateById(Candidate candidate);

    /**
     * 根据ID获取候选人
     */
    Candidate getById(Long id);

    /**
     * 获取所有候选人
     */
    List<Candidate> list();

    /**
     * 根据姓名查询候选人
     */
    Candidate getByName(String name);

    /**
     * 更新面试问题
     */
    void updateInterviewQuestions(Long id, String questionsJson);

    /**
     * 更新AI分析
     */
    void updateAiAnalysis(Long id, String analysisJson);

    /**
     * 更新简历文件路径
     */
    void updateResumeFilePath(Long id, String filePath);

    /**
     * 更新原始简历文本
     */
    void updateRawResumeText(Long id, String rawResumeText);

    /**
     * 更新候选人状态
     */
    void updateStatus(Long id, String status);

    /**
     * 根据状态查询候选人列表
     */
    List<Candidate> listByStatus(String status);

    /**
     * 删除候选人
     */
    boolean deleteById(Long id);
}
