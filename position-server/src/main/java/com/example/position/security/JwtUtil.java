package com.example.position.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具：签发与解析访问令牌
 * <p>payload 包含：sub=用户ID、username、sv=会话版本号（用于单点登录踢下线校验）</p>
 */
@Component
public class JwtUtil {

    private static final String CLAIM_USERNAME = "username";
    private static final String CLAIM_SESSION_VERSION = "sv";

    private final SecretKey secretKey;
    private final long expireSeconds;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.access-token-expire-seconds}") long expireSeconds) {
        byte[] keyBytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("jwt.secret 长度至少需要 32 字节(256 bit)，请通过环境变量 JWT_SECRET 配置");
        }
        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
        this.expireSeconds = expireSeconds;
    }

    /**
     * 签发访问令牌
     */
    public String createToken(Long userId, String username, int sessionVersion) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(CLAIM_USERNAME, username)
                .claim(CLAIM_SESSION_VERSION, sessionVersion)
                .issuedAt(new Date(now))
                .expiration(new Date(now + expireSeconds * 1000L))
                .signWith(secretKey)
                .compact();
    }

    /**
     * 解析并校验令牌（签名、过期时间），解析失败会抛出 JwtException
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }

    public static String getUsername(Claims claims) {
        return claims.get(CLAIM_USERNAME, String.class);
    }

    public static int getSessionVersion(Claims claims) {
        Integer value = claims.get(CLAIM_SESSION_VERSION, Integer.class);
        return value == null ? 0 : value;
    }
}
