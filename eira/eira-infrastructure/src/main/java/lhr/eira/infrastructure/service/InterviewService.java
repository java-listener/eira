package lhr.eira.infrastructure.service;

import lhr.eira.infrastructure.entity.Interview;

import java.util.List;

/**
 * 面试服务接口
 */
public interface InterviewService {

    /**
     * 保存面试记录
     */
    boolean save(Interview interview);

    /**
     * 更新面试记录
     */
    boolean updateById(Interview interview);

    /**
     * 根据ID获取面试记录
     */
    Interview getById(Long id);

    /**
     * 根据候选人ID获取面试记录列表
     */
    List<Interview> getByCandidateId(Long candidateId);

    /**
     * 安排面试
     */
    void scheduleInterview(Long candidateId, String time, String interviewer, String type);

    /**
     * 发送Offer
     */
    void sendOffer(Long candidateId, String salary);

    /**
     * 完成面试
     */
    void completeInterview(Long id, String notes, String aiSuggestions);

    /**
     * 取消面试
     */
    void cancelInterview(Long id);

    /**
     * 获取候选人的最新面试记录
     */
    Interview getLatestInterview(Long candidateId);

    /**
     * 根据状态查询面试列表
     */
    List<Interview> listByStatus(String status);

    /**
     * 删除面试记录
     */
    boolean deleteById(Long id);
}
