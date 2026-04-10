package lhr.eira.infrastructure.tools;

import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lhr.eira.infrastructure.entity.Candidate;
import lhr.eira.infrastructure.entity.Interview;
import lhr.eira.infrastructure.service.CandidateService;
import lhr.eira.infrastructure.service.InterviewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 日程安排工具类
 * AI 可通过此工具预约面试、取消面试、发送面试邀请等
 */
@Component
public class ScheduleTools {

    private static final Logger log = LoggerFactory.getLogger(ScheduleTools.class);

    private final CandidateService candidateService;
    private final InterviewService interviewService;
    private final EmailTools emailTools;

    public ScheduleTools(CandidateService candidateService,
                        InterviewService interviewService,
                        EmailTools emailTools) {
        this.candidateService = candidateService;
        this.interviewService = interviewService;
        this.emailTools = emailTools;
    }

    @Tool("""
            当用户想要安排面试、预约时间时调用此方法。
            参数：
            - candidateName: 候选人姓名（必填）
            - timeString: 面试时间，格式如'2024-01-15 14:00'（必填）
            - interviewer: 面试官姓名（必填）
            - interviewType: 面试类型，可选 TECH/HR/FINAL（可选，默认TECH）

            此方法会：
            1. 预约面试并创建面试记录
            2. 更新候选人状态为 INTERVIEWING
            3. 自动发送面试邀请邮件给候选人
            """)
    public String bookInterview(
            @ToolMemoryId String sessionId,
            String candidateName,
            String timeString,
            String interviewer,
            String interviewType) {
        try {
            // 1. 根据候选人姓名查询
            Candidate candidate = candidateService.getByName(candidateName);

            if (candidate == null) {
                return "未找到候选人：" + candidateName;
            }

            // 2. 预约面试
            String type = (interviewType != null && !interviewType.isBlank())
                    ? interviewType : "TECH";
            interviewService.scheduleInterview(candidate.getId(), timeString, interviewer, type);

            // 3. 更新候选人状态
            candidateService.updateStatus(candidate.getId(), "INTERVIEWING");

            // 4. 发送面试邀请邮件
            String emailResult = emailTools.sendInterviewInvitationEmail(sessionId, candidateName, timeString);

            log.info("预约面试成功：{}，时间：{}，面试官：{}", candidateName, timeString, interviewer);

            return String.format("""
                    面试安排成功！

                    【面试信息】
                    候选人：%s
                    时间：%s
                    面试官：%s
                    类型：%s

                    %s
                    """, candidateName, timeString, interviewer, type, emailResult);
        } catch (Exception e) {
            log.error("预约面试失败", e);
            return "预约面试失败：" + e.getMessage();
        }
    }

    @Tool("取消已安排的面试，参数为候选人姓名")
    public String cancelInterview(
            @ToolMemoryId String sessionId,
            String candidateName) {
        try {
            Candidate candidate = candidateService.getByName(candidateName);

            if (candidate == null) {
                return "未找到候选人：" + candidateName;
            }

            // 获取最新的面试记录
            Interview latestInterview = interviewService.getLatestInterview(candidate.getId());

            if (latestInterview == null) {
                return "未找到 " + candidateName + " 的面试记录";
            }

            interviewService.cancelInterview(latestInterview.getId());

            return "已取消 " + candidateName + " 的面试";
        } catch (Exception e) {
            return "取消面试失败：" + e.getMessage();
        }
    }

    @Tool("查询候选人的面试历史，参数为候选人姓名")
    public String getInterviewHistory(
            @ToolMemoryId String sessionId,
            String candidateName) {
        try {
            Candidate candidate = candidateService.getByName(candidateName);

            if (candidate == null) {
                return "未找到候选人：" + candidateName;
            }

            List<Interview> interviews = interviewService.getByCandidateId(candidate.getId());

            if (interviews.isEmpty()) {
                return candidateName + " 暂无面试记录";
            }

            StringBuilder sb = new StringBuilder();
            sb.append(candidateName).append(" 的面试历史：\n");

            for (Interview interview : interviews) {
                sb.append("- 时间：").append(interview.getInterviewTime())
                  .append("，类型：").append(interview.getInterviewType())
                  .append("，状态：").append(interview.getStatus())
                  .append("\n");
            }

            return sb.toString();
        } catch (Exception e) {
            return "查询面试历史失败：" + e.getMessage();
        }
    }
}
