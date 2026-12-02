package com.petclinic.common.tenant;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 服务侧拦截器：从内部头重建 {@link TenantContext}。
 *
 * <p>只信任 Gateway 注入的内部头，不直接读客户端 JWT。下游服务若被绕过网关直连，
 * 头里不会有这些值，租户为空，写操作会被拦截器拒绝——实现纵深防御。</p>
 */
public class TenantContextInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String tenantId = request.getHeader(AuthHeaders.TENANT_ID);
        String userId = request.getHeader(AuthHeaders.USER_ID);
        String roles = request.getHeader(AuthHeaders.ROLES);

        if (StringUtils.hasText(tenantId) || StringUtils.hasText(userId)) {
            Set<String> roleSet = StringUtils.hasText(roles)
                    ? Arrays.stream(roles.split(",")).map(String::trim).filter(StringUtils::hasText).collect(Collectors.toSet())
                    : Set.of();
            TenantContext.set(new TenantUser(
                    StringUtils.hasText(userId) ? Long.parseLong(userId) : null,
                    tenantId,
                    roleSet));
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        TenantContext.clear();
    }
}
