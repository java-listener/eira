package lhr.eira.common.base;

import lhr.eira.common.dto.common.ApiResponse;
import org.springframework.web.bind.annotation.RestController;

/**
 * 控制器基类
 */
@RestController
public abstract class BaseController {
    /**
     * 成功响应
     */
    protected <T> ApiResponse<T> success(T data) {
        return ApiResponse.success(data);
    }

    /**
     * 成功响应（带消息）
     */
    protected <T> ApiResponse<T> success(String message, T data) {
        return ApiResponse.success(message, data);
    }

    /**
     * 失败响应
     */
    protected <T> ApiResponse<T> error(String message) {
        return ApiResponse.error(message);
    }
}
