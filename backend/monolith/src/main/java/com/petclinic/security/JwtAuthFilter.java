package com.petclinic.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petclinic.common.api.Result;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.common.tenant.AuthHeaders;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.regex.Pattern;

/**
 * JWT 验签过滤器（单体版的「网关守门人」）。
 *
 * <p>微服务时期这件事由 Gateway 的 {@code JwtAuthGlobalFilter} 完成：验签后把
 * userId / roles / tenantId 以内部头透传给下游服务，服务侧
 * {@code TenantContextInterceptor} 再据此重建租户上下文。</p>
 *
 * <p>单体化后网关被移除，这里用同一个契约在单体内部实现一遍：</p>
 * <ol>
 *   <li>白名单路径（登录、注册、健康检查、接口文档）直接放行；</li>
 *   <li>校验 {@code Authorization: Bearer <jwt>}，验签失败返回 401；</li>
 *   <li>校验请求头 {@code X-Tenant-ID} 与 JWT 中 tenantId 一致，且格式合法，否则 403；</li>
 *   <li>用验签结果重写内部头（覆盖客户端自带的 X-User-Id / X-User-Roles / X-Tenant-ID），
 *       杜绝客户端伪造身份头。</li>
 * </ol>
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final Pattern TENANT_PATTERN = Pattern.compile("^[a-z0-9]{4,16}$");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final SecretKey key;

    /** 无需登录即可访问的路径前缀 */
    private final List<String> whitelist;

    public JwtAuthFilter(@Value("${petclinic.jwt.secret}") String secret,
                         @Value("${petclinic.security.whitelist:}") String whitelistRaw) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.whitelist = Arrays.stream(whitelistRaw.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // 跨域预检直接放行（前端一般同源，兜底）
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();

        // 1. 白名单放行（登录 / 注册 / 健康检查 / 文档）
        if (isWhitelisted(path)) {
            chain.doFilter(request, response);
            return;
        }

        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, ErrorCode.UNAUTHORIZED);
            return;
        }

        Claims claims;
        String userId;
        String roles;
        String tenantId;
        try {
            claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(auth.substring(7))
                    .getPayload();
            userId = String.valueOf(claims.get("userId"));
            roles = String.valueOf(claims.get("roles"));
            tenantId = String.valueOf(claims.get("tenantId"));
        } catch (Exception e) {
            log.warn("JWT 验签失败 path={} reason={}", path, e.getMessage());
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, ErrorCode.UNAUTHORIZED);
            return;
        }

        // 2. 租户头校验：必须与凭证一致，避免越权跨租户
        String headerTenant = request.getHeader(AuthHeaders.TENANT_ID);
        if (StringUtils.hasText(headerTenant) && !headerTenant.equals(tenantId)) {
            log.warn("租户标识与凭证不一致 header={} jwt={} path={}", headerTenant, tenantId, path);
            writeError(response, HttpServletResponse.SC_FORBIDDEN, ErrorCode.TENANT_MISMATCH);
            return;
        }
        if (!StringUtils.hasText(tenantId) || !TENANT_PATTERN.matcher(tenantId).matches()) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, ErrorCode.TENANT_MISMATCH);
            return;
        }

        // 3. 以验签结果重写内部头（覆盖客户端可能伪造的同名头）
        chain.doFilter(new InternalHeaderRequest(request, userId, roles, tenantId), response);
    }

    private boolean isWhitelisted(String path) {
        return whitelist.stream().anyMatch(path::startsWith);
    }

    private void writeError(HttpServletResponse response, int status, ErrorCode errorCode) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(MAPPER.writeValueAsString(Result.fail(errorCode)));
    }

    /**
     * 请求包装器：把验签得到的身份信息写入内部头，并屏蔽客户端自带的同名头。
     */
    private static final class InternalHeaderRequest extends HttpServletRequestWrapper {

        private final String userId;
        private final String roles;
        private final String tenantId;

        private InternalHeaderRequest(HttpServletRequest request, String userId, String roles, String tenantId) {
            super(request);
            this.userId = userId;
            this.roles = roles;
            this.tenantId = tenantId;
        }

        @Override
        public String getHeader(String name) {
            if (AuthHeaders.USER_ID.equalsIgnoreCase(name)) {
                return userId;
            }
            if (AuthHeaders.ROLES.equalsIgnoreCase(name)) {
                return roles;
            }
            if (AuthHeaders.TENANT_ID.equalsIgnoreCase(name)) {
                return tenantId;
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (AuthHeaders.USER_ID.equalsIgnoreCase(name)
                    || AuthHeaders.ROLES.equalsIgnoreCase(name)
                    || AuthHeaders.TENANT_ID.equalsIgnoreCase(name)) {
                return Collections.enumeration(Collections.singletonList(getHeader(name)));
            }
            return super.getHeaders(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = new ArrayList<>(Collections.list(super.getHeaderNames()));
            for (String injected : List.of(AuthHeaders.USER_ID, AuthHeaders.ROLES, AuthHeaders.TENANT_ID)) {
                boolean exists = names.stream().anyMatch(n -> n.equalsIgnoreCase(injected));
                if (!exists) {
                    names.add(injected);
                }
            }
            return Collections.enumeration(names);
        }
    }
}
