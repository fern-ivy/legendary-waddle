package com.petclinic.user.security;

import com.petclinic.user.entity.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * JWT 签发服务（登录时调用）。
 *
 * <p>签发的 token 结构与 Gateway 验签过滤器契约一致：
 * claim 为 {@code userId} / {@code roles} / {@code tenantId}，密钥与 Gateway 共用同一个
 * {@code JWT_SECRET}。密钥必须一致，否则 Gateway 验签失败。</p>
 */
@Service
public class JwtService {

    /** 令牌有效期，2 小时 */
    private static final Duration TTL = Duration.ofHours(2);

    private final SecretKey key;

    public JwtService(@Value("${petclinic.jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 为用户签发 JWT。
     *
     * @param user 已通过密码校验的用户
     * @return JWT 字符串（不含 Bearer 前缀）
     */
    public String issue(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("userId", user.getId())
                .claim("roles", user.getRole())
                .claim("tenantId", user.getTenantId())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(TTL)))
                .signWith(key)
                .compact();
    }
}
