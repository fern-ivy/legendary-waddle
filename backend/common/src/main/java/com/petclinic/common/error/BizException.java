package com.petclinic.common.error;

import com.petclinic.common.api.Result;
import com.petclinic.common.error.ErrorCode;
import lombok.Getter;

/**
 * 业务异常。抛出后由全局异常处理器统一转换为 {@link Result}。
 */
@Getter
public class BizException extends RuntimeException {

    private final int code;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }
}
