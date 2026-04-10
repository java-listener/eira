package lhr.eira.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import lhr.eira.knowledge.entity.KnowledgeDocument;
import org.apache.ibatis.annotations.Mapper;

/**
 * 知识库文档Mapper
 */
@Mapper
public interface KnowledgeDocumentMapper extends BaseMapper<KnowledgeDocument> {
}
