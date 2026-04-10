package lhr.eira.common.base;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 实体基类 (MyBatis-Plus)
 */
@Data
public abstract class BaseEntity {
    /** 主键ID */
    @TableId(type = IdType.AUTO)
    protected Long id;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    protected LocalDateTime createdAt;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    protected LocalDateTime updatedAt;

    /** 删除标记（逻辑删除） */
    @TableLogic
    protected Integer deleted;
}
