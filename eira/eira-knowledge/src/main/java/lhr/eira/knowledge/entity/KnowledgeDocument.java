package lhr.eira.knowledge.entity;

import lhr.eira.common.base.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 知识库文档实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("knowledge_documents")
public class KnowledgeDocument extends BaseEntity {

    /**
     * 文档标题
     */
    private String title;

    /**
     * 文档内容
     */
    private String content;

    /**
     * 文档类型：HANDBOOK-员工手册，POLICY-公司政策，PROCEDURE-流程制度
     */
    private String docType;

    /**
     * 文件OSS路径
     */
    private String filePath;

    /**
     * 文档摘要
     */
    private String summary;
}
