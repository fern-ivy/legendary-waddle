package com.petclinic.user.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新用户请求。仅允许更新可安全修改的字段，密码、角色变更走独立接口。
 */
@Data
public class UserUpdateRequest {

    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    @Size(max = 64, message = "姓名过长")
    private String realName;

    /** 状态：1 启用 0 禁用 */
    private Integer status;
}
