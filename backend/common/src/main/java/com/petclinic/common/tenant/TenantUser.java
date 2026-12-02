package com.petclinic.common.tenant;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Set;

/**
 * 当前登录用户 + 租户信息（从 JWT 解析而来）。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TenantUser implements Serializable {

    /** 用户 ID（sub） */
    private Long userId;
    /** 租户 ID */
    private String tenantId;
    /** 角色集合，如 ADMIN / VET / OWNER */
    private Set<String> roles;
}
