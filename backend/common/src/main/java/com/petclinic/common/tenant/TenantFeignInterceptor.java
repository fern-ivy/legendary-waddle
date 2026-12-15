package com.petclinic.common.tenant;

import feign.RequestInterceptor;
import feign.RequestTemplate;

/**
 * Feign 拦截器：把当前线程租户上下文透传到下游服务请求头。
 *
 * <p>跨服务调用时，下游需要知道「这次调用是替哪个租户做的」。
 * 由于 Feign 走独立线程池，不能依赖 ThreadLocal 自动传递，必须手动透传。</p>
 */
public class TenantFeignInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        TenantUser user = TenantContext.get();
        if (user == null) {
            return;
        }
        if (user.getTenantId() != null) {
            template.header(AuthHeaders.TENANT_ID, user.getTenantId());
        }
        if (user.getUserId() != null) {
            template.header(AuthHeaders.USER_ID, String.valueOf(user.getUserId()));
        }
        if (user.getRoles() != null && !user.getRoles().isEmpty()) {
            template.header(AuthHeaders.ROLES, String.join(",", user.getRoles()));
        }
    }
}
