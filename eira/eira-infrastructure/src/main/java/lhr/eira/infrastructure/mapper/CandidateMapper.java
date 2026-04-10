package lhr.eira.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import lhr.eira.infrastructure.entity.Candidate;
import org.apache.ibatis.annotations.Mapper;

/**
 * 候选人 Mapper 接口
 */
@Mapper
public interface CandidateMapper extends BaseMapper<Candidate> {
}
