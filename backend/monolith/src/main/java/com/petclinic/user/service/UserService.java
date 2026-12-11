package com.petclinic.user.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.user.dto.LoginRequest;
import com.petclinic.user.dto.LoginResponse;
import com.petclinic.user.dto.RegisterRequest;
import com.petclinic.user.dto.UserCreateRequest;
import com.petclinic.user.dto.UserQueryRequest;
import com.petclinic.user.dto.UserUpdateRequest;
import com.petclinic.user.dto.UserVO;

/**
 * 用户业务服务。
 */
public interface UserService {

    /** 创建用户（返回新用户脱敏视图） */
    UserVO create(UserCreateRequest request);

    /** 分页查询用户 */
    IPage<UserVO> page(UserQueryRequest request);

    /** 按 ID 查询单个用户 */
    UserVO getById(Long id);

    /** 更新用户基本信息 */
    UserVO update(Long id, UserUpdateRequest request);

    /** 删除用户（逻辑删除） */
    void delete(Long id);

    /** 登录：校验账号密码并签发 JWT */
    LoginResponse login(LoginRequest request);

    /** 自助注册：角色固定为 OWNER，注册成功后直接返回登录态 */
    LoginResponse register(RegisterRequest request);
}
