package com.petclinic.common.api;

import com.petclinic.common.error.ErrorCode;
import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应体。
 *
 * <p>所有对外接口（经 Gateway 转发）均返回此结构，前端据此做统一错误处理。
 * 约定：{@code code == 0} 表示成功，其余为业务错误码。</p>
 *
 * @param <T> 数据负载类型
 */
@Data
public class Result<T> implements Serializable {

    /** 业务码，0 表示成功 */
    private int code;
    /** 提示信息 */
    private String message;
    /** 数据负载 */
    private T data;
    /** 链路追踪 ID，便于按 traceId 串日志 */
    private String traceId;

    public Result() {
    }

    public Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> ok(T data) {
        return new Result<>(ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getMessage(), data);
    }

    public static <T> Result<T> fail(ErrorCode errorCode) {
        return new Result<>(errorCode.getCode(), errorCode.getMessage(), null);
    }

    public static <T> Result<T> fail(ErrorCode errorCode, String message) {
        return new Result<>(errorCode.getCode(), message, null);
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }
}
