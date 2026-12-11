package com.petclinic.user.controller;

import com.petclinic.common.api.Result;
import com.petclinic.user.dto.LoginRequest;
import com.petclinic.user.dto.LoginResponse;
import com.petclinic.user.dto.RegisterRequest;
import com.petclinic.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口（登录 / 注册）。
 *
 * <p>经网关后路径为 /api/user/auth/**（已在网关白名单中，无需 token）。
 * 前端需携带 X-Tenant-ID 头以指定租户。</p>
 */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    /** 登录：校验账号密码，签发 JWT */
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(userService.login(request));
    }

    /** 自助注册：角色固定为 OWNER，注册成功后直接返回登录态 */
    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(userService.register(request));
    }
}
