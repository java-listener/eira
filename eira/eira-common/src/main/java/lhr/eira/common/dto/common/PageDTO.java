package lhr.eira.common.dto.common;

import lombok.Data;

/**
 * 分页参数 DTO
 */
@Data
public class PageDTO {
    /** 当前页码（从1开始） */
    private Integer pageNum = 1;

    /** 每页大小 */
    private Integer pageSize = 10;

    /** 总记录数 */
    private Long total;

    /** 总页数 */
    private Integer totalPages;
}
