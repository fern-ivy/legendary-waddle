package com.petclinic.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petclinic.common.api.Result;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.common.tenant.TenantUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * 角色鉴权拦截器：校验当前请求是否具备 {@link RequireRole} 声明的角色。
 *
 * <p>流程：取方法上的 {@link RequireRole}，若无则回退到类上的；都没有则直接放行。
 * 校验时读取 {@link TenantContext} 中的角色集合，命中 {@link RequireRole#value()} 或
 * {@link RequireRole#any()} 即通过，否则返回 403（统一 {@link Result} 结构）。</p>
 *
 * <p>仅对下游业务服务（Servlet 栈）生效；网关是响应式栈，不经过此拦截器。</p>
 */
public class RoleAuthInterceptor implements HandlerInterceptor {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole == null) {
            return true;
        }

        Set<String> required = new HashSet<>(Arrays.asList(requireRole.value()));
        required.addAll(Arrays.asList(requireRole.any()));
        // 注解未声明任何角色时视为无效配置，直接放行（避免误拦所有接口）
        if (required.isEmpty()) {
            return true;
        }

        TenantUser user = TenantContext.get();
        Set<String> userRoles = user == null ? Set.of() : user.getRoles();

        boolean granted = userRoles != null
                && required.stream().anyMatch(userRoles::contains);

        if (granted) {
            return true;
        }

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(MAPPER.writeValueAsString(
                Result.fail(ErrorCode.FORBIDDEN, "需要角色：" + required)));
        return false;
    }
}
