package com.petclinic.user.dto;

import com.petclinic.user.entity.User;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户信息视图对象（脱敏后下发给前端）。
 *
 * <p>永不包含 {@code passwordHash}；手机号按 3-4 位规则脱敏。</p>
 */
@Data
public class UserVO {

    private Long id;
    private String username;
    private String phone;
    private String realName;
    private String role;
    private Integer status;
    private LocalDateTime createdAt;

    public static UserVO from(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setPhone(maskPhone(user.getPhone()));
        vo.setRealName(user.getRealName());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setCreatedAt(user.getCreatedAt());
        return vo;
    }

    /** 手机号脱敏：138****5678 */
    private static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
