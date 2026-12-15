package com.petclinic.common.tenant;

/**
 * 租户上下文。
 *
 * <p>基于 ThreadLocal 保存当前请求的租户 ID 与操作者信息，供：
 * <ul>
 *   <li>MyBatis-Plus 租户拦截器自动注入 {@code WHERE tenant_id = ?}</li>
 *   <li>业务代码做越权校验（不信任前端传的 ownerId）</li>
 * </ul>
 *
 * <p><b>三个坑必须注意</b>（见落地方案 2.3）：</p>
 * <ol>
 *   <li>MQ 消费者不在 HTTP 链路，需从消息 Header 手动 {@link #set(TenantUser)}；</li>
 *   <li>定时任务 / 异步线程池必须显式透传，ThreadLocal 不会自动跟随；</li>
 *   <li>请求结束务必 {@link #clear()}，防止线程复用导致串租户。</li>
 * </ol>
 */
public final class TenantContext {

    private static final ThreadLocal<TenantUser> HOLDER = new ThreadLocal<>();

    private TenantContext() {
    }

    /** 当前租户 ID，未登录时为 null */
    public static String tenantId() {
        TenantUser u = HOLDER.get();
        return u == null ? null : u.getTenantId();
    }

    /** 当前登录用户 ID，未登录时为 null */
    public static Long userId() {
        TenantUser u = HOLDER.get();
        return u == null ? null : u.getUserId();
    }

    public static TenantUser get() {
        return HOLDER.get();
    }

    public static void set(TenantUser user) {
        HOLDER.set(user);
    }

    public static void clear() {
        HOLDER.remove();
    }
}
