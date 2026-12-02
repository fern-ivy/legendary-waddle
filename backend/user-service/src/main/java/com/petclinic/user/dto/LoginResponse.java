package com.petclinic.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 登录响应：JWT 令牌 + 用户脱敏信息。
 */
@Data
@AllArgsConstructor
public class LoginResponse {

    /** JWT 令牌（前端后续以 Authorization: Bearer <token> 携带） */
    private String token;

    /** 用户信息（脱敏） */
    private UserVO user;
}
