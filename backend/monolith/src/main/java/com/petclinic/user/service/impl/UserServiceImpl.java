package com.petclinic.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.user.dto.LoginRequest;
import com.petclinic.user.dto.LoginResponse;
import com.petclinic.user.dto.RegisterRequest;
import com.petclinic.user.dto.UserCreateRequest;
import com.petclinic.user.dto.UserQueryRequest;
import com.petclinic.user.dto.UserUpdateRequest;
import com.petclinic.user.dto.UserVO;
import com.petclinic.user.entity.User;
import com.petclinic.user.mapper.UserMapper;
import com.petclinic.user.security.JwtService;
import com.petclinic.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 用户业务实现。
 *
 * <p>租户隔离由 MyBatis-Plus 拦截器自动完成（所有查询自动带 tenant_id 条件），
 * 因此这里无需手动拼接租户；但「用户名租户内唯一」仍需在创建时显式校验，
 * 因为唯一索引是 (tenant_id, username) 组合。</p>
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final JwtService jwtService;

    /** BCrypt 强度，10 为业界常用默认 */
    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(10);

    @Override
    @Transactional
    public UserVO create(UserCreateRequest request) {
        return UserVO.from(insertUser(request));
    }

    /** 组装并入库用户（create 与 register 共用），返回落库后的实体 */
    private User insertUser(UserCreateRequest request) {
        // 1. 用户名租户内唯一性校验（避免触发唯一索引异常，转为友好业务错误）
        long count = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername()));
        if (count > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "登录名已存在");
        }

        // 2. 组装实体：密码哈希、状态默认启用；tenant_id 由拦截器自动填充
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPasswordHash(ENCODER.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setRealName(request.getRealName());
        user.setRole(request.getRole());
        user.setStatus(1);

        userMapper.insert(user);
        return user;
    }

    @Override
    public IPage<UserVO> page(UserQueryRequest request) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .like(StringUtils.hasText(request.getKeyword()), User::getUsername, request.getKeyword())
                .eq(StringUtils.hasText(request.getRole()), User::getRole, request.getRole())
                .orderByDesc(User::getId);

        IPage<User> page = userMapper.selectPage(
                new Page<>(request.getPageNum(), request.getPageSize()), wrapper);

        // 实体分页 -> VO 分页（脱敏）
        return page.convert(UserVO::from);
    }

    @Override
    public UserVO getById(Long id) {
        User user = requireUser(id);
        return UserVO.from(user);
    }

    @Override
    @Transactional
    public UserVO update(Long id, UserUpdateRequest request) {
        User user = requireUser(id);

        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getRealName() != null) {
            user.setRealName(request.getRealName());
        }
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }

        userMapper.updateById(user);
        return UserVO.from(user);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        requireUser(id);
        // @TableLogic 会把 deleteById 转为 UPDATE deleted=1（逻辑删除）
        userMapper.deleteById(id);
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        // 1. 登录前必须指定租户（多租户语义：先选租户再登录）
        String tenantId = TenantContext.tenantId();
        if (!StringUtils.hasText(tenantId)) {
            throw new BizException(ErrorCode.TENANT_MISSING, "请先指定租户（X-Tenant-ID）");
        }

        // 2. 按用户名查用户（租户拦截器自动追加 tenant_id 条件，天然限定在本租户内）
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername()));
        if (user == null) {
            // 不区分「用户不存在」和「密码错误」，避免账号枚举
            throw new BizException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }

        // 3. 校验状态与密码
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已被禁用");
        }
        if (!ENCODER.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }

        // 4. 签发 JWT
        String token = jwtService.issue(user);
        return new LoginResponse(token, UserVO.from(user));
    }

    @Override
    @Transactional
    public LoginResponse register(RegisterRequest request) {
        // 注册前必须指定租户（与登录一致：先选租户再注册）
        String tenantId = TenantContext.tenantId();
        if (!StringUtils.hasText(tenantId)) {
            throw new BizException(ErrorCode.TENANT_MISSING, "请先指定租户（X-Tenant-ID）");
        }

        // 复用 create 的校验与入库逻辑，但角色固定为 OWNER（自助注册不能自选角色）
        UserCreateRequest createRequest = new UserCreateRequest();
        createRequest.setUsername(request.getUsername());
        createRequest.setPassword(request.getPassword());
        createRequest.setPhone(request.getPhone());
        createRequest.setRealName(request.getRealName());
        createRequest.setRole("OWNER");

        User user = insertUser(createRequest);

        // 注册成功直接签发 token，返回登录态
        return new LoginResponse(jwtService.issue(user), UserVO.from(user));
    }

    /** 查询用户，不存在则抛业务异常 */
    private User requireUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }
}
