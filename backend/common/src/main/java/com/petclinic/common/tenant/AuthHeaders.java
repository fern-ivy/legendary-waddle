package com.petclinic.common.tenant;

/**
 * 租户/用户信息在请求头中的传递常量。
 *
 * <p>JWT 已带 sub / roles / tenant，Gateway 验签后把这些值以内部头透传给下游服务，
 * 服务侧拦截器据此重建 {@link TenantContext}。</p>
 */
public final class AuthHeaders {

    /** 租户 ID（Gateway 已校验格式 ^[a-z0-9]{4,16}$ 且与 JWT 一致） */
    public static final String TENANT_ID = "X-Tenant-ID";

    /** 用户 ID */
    public static final String USER_ID = "X-User-Id";

    /** 角色列表，逗号分隔 */
    public static final String ROLES = "X-User-Roles";

    private AuthHeaders() {
    }
}
