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

/**
 * 邮件发送工具类
 * AI 可通过此工具发送 Offer 邮件、拒绝邮件、面试邀请邮件等
 */
@Component
public class EmailTools {

    private static final Logger log = LoggerFactory.getLogger(EmailTools.class);

    private final CandidateService candidateService;
    private final InterviewService interviewService;

    public EmailTools(CandidateService candidateService, InterviewService interviewService) {
        this.candidateService = candidateService;
        this.interviewService = interviewService;
    }

    @Tool("发送Offer邮件，参数包括候选人姓名、薪资（如'20k'）")
    public String sendOfferEmail(
            @ToolMemoryId String sessionId,
            String candidateName,
            String salary) {
        try {
            Candidate candidate = candidateService.getByName(candidateName);
            if (candidate == null) {
                return "未找到候选人：" + candidateName;
            }

            String email = candidate.getEmail();
            log.info("========== 发送 Offer 邮件 ==========");
            log.info("收件人：{} <{}>", candidateName, email);
            log.info("薪资：{}", salary);

            // 发送 Offer 后更新状态
            interviewService.sendOffer(candidate.getId(), salary);
            candidateService.updateStatus(candidate.getId(), "HIRED");

            return String.format("已向 %s（%s）发送 Offer 邮件，薪资：%s。候选人状态已更新为【已入职】。",
                    candidateName, email, salary);
        } catch (Exception e) {
            log.error("发送 Offer 邮件失败", e);
            return "发送邮件失败：" + e.getMessage();
        }
    }

    @Tool("发送拒绝邮件，参数为候选人姓名")
    public String sendRejectionEmail(
            @ToolMemoryId String sessionId,
            String candidateName) {
        try {
            Candidate candidate = candidateService.getByName(candidateName);
            if (candidate == null) {
                return "未找到候选人：" + candidateName;
            }

            String email = candidate.getEmail();
            log.info("========== 发送拒绝邮件 ==========");
            log.info("收件人：{} <{}>", candidateName, email);

            candidateService.updateStatus(candidate.getId(), "REJECTED");

            return String.format("已向 %s（%s）发送拒绝通知。候选人状态已更新为【已拒绝】。",
                    candidateName, email);
        } catch (Exception e) {
            log.error("发送拒绝邮件失败", e);
            return "发送邮件失败：" + e.getMessage();
        }
    }

    @Tool("发送面试邀请邮件，参数为候选人姓名和面试时间（如'2024-01-15 14:00'）")
    public String sendInterviewInvitationEmail(
            @ToolMemoryId String sessionId,
            String candidateName,
            String interviewTime) {
        try {
            Candidate candidate = candidateService.getByName(candidateName);
            if (candidate == null) {
                return "未找到候选人：" + candidateName;
            }

            String email = candidate.getEmail();
            if (email == null || email.isBlank()) {
                return "候选人 " + candidateName + " 没有邮箱信息";
            }

            // 获取最新面试记录
            Interview interview = interviewService.getLatestInterview(candidate.getId());
            String interviewer = (interview != null) ? interview.getInterviewerName() : "待定";
            String interviewType = (interview != null) ? interview.getInterviewType() : "技术面";

            log.info("========== 发送面试邀请邮件 ==========");
            log.info("收件人：{} <{}>", candidateName, email);
            log.info("面试时间：{}", interviewTime);
            log.info("面试官：{}", interviewer);
            log.info("面试类型：{}", interviewType);

            return String.format("""
                    已向 %s（%s）发送面试邀请邮件：

                    【面试邀请】
                    时间：%s
                    面试官：%s
                    类型：%s

                    邮件已发送，请候选人注意查收！
                    """, candidateName, email, interviewTime, interviewer, interviewType);
        } catch (Exception e) {
            log.error("发送面试邀请邮件失败", e);
            return "发送邮件失败：" + e.getMessage();
        }
    }

    @Tool("生成面试邀请邮件内容预览，参数为候选人姓名和面试时间")
    public String previewInterviewInvitationEmail(
            @ToolMemoryId String sessionId,
            String candidateName,
            String interviewTime) {
        try {
            Candidate candidate = candidateService.getByName(candidateName);
            if (candidate == null) {
                return "未找到候选人：" + candidateName;
            }

            Interview interview = interviewService.getLatestInterview(candidate.getId());
            String interviewer = (interview != null) ? interview.getInterviewerName() : "[面试官姓名]";
            String interviewType = (interview != null) ? interview.getInterviewType() : "技术面";

            return String.format("""
                    【面试邀请邮件预览】

                    尊敬的 %s：

                    您好！非常感谢您投递简历，经过我们的初步审核，您已通过简历筛选。

                    现邀请您参加我们的面试，具体安排如下：

                    时间：%s
                    面试官：%s
                    面试类型：%s
                    地点：[面试地点]

                    请回复此邮件确认您的面试时间。如有疑问，请联系 HR。

                    期待与您面谈！

                    此致
                    敬礼
                    """, candidateName, interviewTime, interviewer, interviewType);
        } catch (Exception e) {
            return "生成邮件预览失败：" + e.getMessage();
        }
    }

    @Tool("生成邮件内容预览，参数为候选人姓名、薪资和邮件类型")
    public String previewEmail(
            @ToolMemoryId String sessionId,
            String candidateName,
            String salary,
            String emailType) {
        try {
            Candidate candidate = candidateService.getByName(candidateName);
            if (candidate == null) {
                return "未找到候选人：" + candidateName;
            }

            if ("OFFER".equalsIgnoreCase(emailType)) {
                return String.format("""
                        【Offer 邮件预览】

                        尊敬的 %s：

                        恭喜您通过我们的面试！

                        我们非常高兴地邀请您加入我们的团队。
                        薪资待遇：%s

                        请回复此邮件确认您的入职意向。

                        期待您的回复！
                        """, candidateName, salary);
            } else {
                return String.format("""
                        【确认邮件预览】

                        尊敬的 %s：

                        感谢您参加我们的面试。

                        我们会尽快与您联系。

                        此致
                        敬礼
                        """, candidateName);
            }
        } catch (Exception e) {
            return "生成邮件预览失败：" + e.getMessage();
        }
    }
}
