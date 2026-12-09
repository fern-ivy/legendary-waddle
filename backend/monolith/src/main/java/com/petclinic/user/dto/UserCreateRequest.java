package com.petclinic.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建用户请求。角色、租户由后端决定，不信任前端传入。
 */
@Data
public class UserCreateRequest {

    @NotBlank(message = "登录名不能为空")
    @Size(max = 64, message = "登录名过长")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度需在 6~64 位之间")
    private String password;

    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    @Size(max = 64, message = "姓名过长")
    private String realName;

    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "^(ADMIN|VET|OWNER)$", message = "角色只能是 ADMIN/VET/OWNER")
    private String role;
}
