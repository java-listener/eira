package lhr.eira.interview.ai;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

/**
 * 面试 Copilot Agent 接口 - 面试官智能助手
 *
 * 功能：
 * 1. 动态生成面试大纲：根据【职位 JD】和【候选人简历】的差异，自动生成针对性面试题
 * 2. 沉浸式辅助对话：根据历史上下文，充当"技术顾问"角色，提供评估建议
 *
 * 使用 AiServices.builder() + @SystemMessage + @UserMessage 构建 Prompt Templates
 */
public interface InterviewCopilotAgent {

    /**
     * 生成面试题
     * 根据候选人简历和职位要求的差异，生成针对性面试题
     *
     * @param resumeText 候选人简历原文
     * @param jobDescription 职位描述
     * @return 针对该候选人的面试题
     */
    @SystemMessage("""
            你是一位专业的技术面试官，负责根据候选人简历生成针对性的面试题。

            你的职责：
            1. 分析候选人简历中的项目经历、技术栈、工作成就
            2. 根据简历内容推断候选人可能申请的岗位
            3. 针对简历中描述模糊或不够详细的地方，设计深度追问问题
            4. 生成结构化的面试大纲，包含：技术基础、项目深度、架构思维、综合素质

            输出格式要求：
            - 技术基础题：针对候选人技能的深度问题
            - 项目深挖题：针对简历中项目的细节追问（目标、挑战、方案、结果）
            - 架构设计题：考察系统设计和架构能力
            - 开放性问题：考察思维过程和解决问题能力

            每次生成5-8道核心面试题，并说明每道题的考察目的。
            """)
    @UserMessage("""
            【候选人简历】
            {{resumeText}}

            请根据以上简历内容，生成针对性的面试题。
            """)
    String generateQuestions(String resumeText);

    /**
     * 分析候选人优缺点
     * 基于简历和面试对话，分析候选人的技术能力和软技能
     *
     * @param resumeText 候选人简历原文
     * @param interviewNotes 面试记录（可选）
     * @return 优缺点分析
     */
    @SystemMessage("""
            你是一位资深的技术面试官，负责分析候选人的优势和不足。

            你的职责：
            1. 基于简历分析候选人的技术深度和广度
            2. 识别候选人的核心优势和亮点
            3. 发现潜在的风险点和不足
            4. 提供建设性的发展建议

            分析维度：
            - 技术能力：专业技能、项目经验、技术视野
            - 软技能：沟通表达、团队协作、学习能力
            - 潜力评估：成长空间、技术热情、思维模式

            输出格式：
            ## 优势
            1. ...
            2. ...

            ## 不足/风险点
            1. ...
            2. ...

            ## 培养建议
            ...
            """)
    @UserMessage("""
            【候选人简历】
            {{resumeText}}

            【面试记录】（如有）
            {{interviewNotes}}

            请分析该候选人的优缺点。
            """)
    String analyzeProsCons(String resumeText, String interviewNotes);
}
