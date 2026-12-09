package com.petclinic.user.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.api.Result;
import com.petclinic.user.dto.UserCreateRequest;
import com.petclinic.user.dto.UserQueryRequest;
import com.petclinic.user.dto.UserUpdateRequest;
import com.petclinic.user.dto.UserVO;
import com.petclinic.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户接口。
 *
 * <p>路径经网关 StripPrefix 后为 /api/user/**（见 gateway 路由）。</p>
 */
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** 新增用户 */
    @PostMapping
    public Result<UserVO> create(@Valid @RequestBody UserCreateRequest request) {
        return Result.ok(userService.create(request));
    }

    /** 分页查询用户 */
    @GetMapping
    public Result<IPage<UserVO>> page(UserQueryRequest request) {
        return Result.ok(userService.page(request));
    }

    /** 查询单个用户 */
    @GetMapping("/{id}")
    public Result<UserVO> get(@PathVariable Long id) {
        return Result.ok(userService.getById(id));
    }

    /** 更新用户 */
    @PutMapping("/{id}")
    public Result<UserVO> update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        return Result.ok(userService.update(id, request));
    }

    /** 删除用户（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return Result.ok();
    }
}
