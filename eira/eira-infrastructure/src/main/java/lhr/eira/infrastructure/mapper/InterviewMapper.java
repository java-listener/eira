package lhr.eira.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import lhr.eira.infrastructure.entity.Interview;
import org.apache.ibatis.annotations.Mapper;

/**
 * 面试记录 Mapper 接口
 */
@Mapper
public interface InterviewMapper extends BaseMapper<Interview> {
}
