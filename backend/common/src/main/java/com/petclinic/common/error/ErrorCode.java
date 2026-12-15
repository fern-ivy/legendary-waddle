package com.petclinic.common.error;

import lombok.Getter;

/**
 * 统一错误码枚举。
 *
 * <p>约定分段：0 成功；1xxx 通用；2xxx 认证鉴权；3xxx 租户；4xxx 业务；5xxx 系统。</p>
 */
@Getter
public enum ErrorCode {

    SUCCESS(0, "成功"),

    // 通用
    PARAM_INVALID(1001, "参数校验失败"),
    NOT_FOUND(1004, "资源不存在"),
    METHOD_NOT_ALLOWED(1005, "请求方法不支持"),

    // 认证鉴权
    UNAUTHORIZED(2001, "未登录或凭证已过期"),
    FORBIDDEN(2003, "无权限访问"),

    // 租户
    TENANT_MISSING(3001, "缺少租户标识"),
    TENANT_MISMATCH(3002, "租户标识与凭证不一致"),

    // 业务：预约防超卖
    STOCK_NOT_READY(4001, "号源未就绪，请稍后再试"),
    SOLD_OUT(4002, "号源已约满"),
    DUPLICATE_APPOINTMENT(4003, "该宠物已预约此时段，请勿重复预约"),
    APPOINTMENT_NOT_FOUND(4004, "预约单不存在"),
    PAY_TIMEOUT(4005, "支付超时，号源已释放"),
    ALREADY_CANCELLED(4006, "预约单已取消，请勿重复操作"),
    CANCEL_NOT_ALLOWED(4007, "当前状态不可取消"),

    // 业务：药房库存
    STOCK_NOT_ENOUGH(4101, "库存不足，无法出库"),
    DRUG_NOT_FOUND(4102, "药品不存在"),

    // 系统
    SYSTEM_ERROR(5000, "系统繁忙，请稍后再试"),
    RATE_LIMITED(5001, "请求过于频繁，请稍后再试");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
