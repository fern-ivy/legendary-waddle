package com.petclinic.gateway.filter;

import com.petclinic.common.tenant.AuthHeaders;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * JWT 验签 + 租户校验全局过滤器。
 *
 * <p>网关只做「你是谁」：验签通过后把 userId / roles / tenantId 以内部头透传给下游。
 * 微服务再做「你能不能」（{@code @PreAuthorize} 二次校验），双层防绕过。</p>
 *
 * <p>租户校验（落地方案 2.3 坑 1）：X-Tenant-ID 格式必须满足 ^[a-z0-9]{4,16}$，
 * 且与 JWT 中的 tenant 一致，否则可越权跨租户。</p>
 */
@Slf4j
@Component
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {

    private static final Pattern TENANT_PATTERN = Pattern.compile("^[a-z0-9]{4,16}$");

    @Value("${petclinic.gateway.jwt.secret}")
    private String secret;

    @Value("#{'${petclinic.gateway.jwt.whitelist:}'.split(',')}")
    private List<String> whitelist;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        // 白名单放行
        if (whitelist.stream().anyMatch(path::startsWith)) {
            return chain.filter(exchange);
        }

        String auth = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            return unauthorized(exchange);
        }

        try {
            SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            Claims claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(auth.substring(7))
                    .getPayload();

            String userId = String.valueOf(claims.get("userId"));
            String roles = String.valueOf(claims.get("roles"));
            String tenantId = String.valueOf(claims.get("tenantId"));

            // 租户头校验
            String headerTenant = exchange.getRequest().getHeaders().getFirst(AuthHeaders.TENANT_ID);
            if (headerTenant != null && !headerTenant.equals(tenantId)) {
                log.warn("租户标识与凭证不一致 header={} jwt={}", headerTenant, tenantId);
                return forbidden(exchange);
            }
            if (tenantId != null && !TENANT_PATTERN.matcher(tenantId).matches()) {
                return forbidden(exchange);
            }

            // 注入内部头透传给下游
            ServerHttpRequest mutated = exchange.getRequest().mutate()
                    .header(AuthHeaders.USER_ID, userId)
                    .header(AuthHeaders.ROLES, roles)
                    .header(AuthHeaders.TENANT_ID, tenantId)
                    .build();

            return chain.filter(exchange.mutate().request(mutated).build());
        } catch (Exception e) {
            log.warn("JWT 验签失败: {}", e.getMessage());
            return unauthorized(exchange);
        }
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    private Mono<Void> forbidden(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
