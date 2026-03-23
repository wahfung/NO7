package com.superdata.security.jwt;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
@DisplayName("JWT Token 提供者测试")
class JwtTokenProviderTest {

    @InjectMocks
    private JwtTokenProvider tokenProvider;

    private static final String JWT_SECRET = "mySecretKeyForJwtTokenProviderTestPurposeOnly12345678901234567890";
    private static final long JWT_EXPIRATION = 3600000L; // 1小时
    private static final long REFRESH_EXPIRATION = 604800000L; // 7天

    private Authentication authentication;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        // 使用反射设置私有字段值
        ReflectionTestUtils.setField(tokenProvider, "jwtSecret", JWT_SECRET);
        ReflectionTestUtils.setField(tokenProvider, "jwtExpiration", JWT_EXPIRATION);
        ReflectionTestUtils.setField(tokenProvider, "refreshExpiration", REFRESH_EXPIRATION);

        // 调用初始化方法
        tokenProvider.init();

        // 创建测试用的认证对象
        userDetails = new User(
                "testuser",
                "password",
                Arrays.asList(
                        new SimpleGrantedAuthority("ROLE_USER"),
                        new SimpleGrantedAuthority("user:list")
                )
        );
        authentication = new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );
    }

    @Test
    @DisplayName("生成访问令牌 - 基于认证对象")
    void generateAccessToken_WithAuthentication_ShouldReturnToken() {
        // When
        String token = tokenProvider.generateAccessToken(authentication);

        // Then
        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();
        assertThat(token.split("\\.")).hasSize(3); // JWT 由三部分组成
    }

    @Test
    @DisplayName("生成访问令牌 - 基于用户名")
    void generateAccessToken_WithUsername_ShouldReturnToken() {
        // When
        String token = tokenProvider.generateAccessToken("testuser");

        // Then
        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();
        assertThat(tokenProvider.getUsernameFromToken(token)).isEqualTo("testuser");
    }

    @Test
    @DisplayName("生成刷新令牌 - 正常流程")
    void generateRefreshToken_WithUsername_ShouldReturnToken() {
        // When
        String token = tokenProvider.generateRefreshToken("testuser");

        // Then
        assertThat(token).isNotNull();
        assertThat(token).isNotEmpty();
        assertThat(tokenProvider.getUsernameFromToken(token)).isEqualTo("testuser");
    }

    @Test
    @DisplayName("从令牌中获取用户名 - 正常流程")
    void getUsernameFromToken_WithValidToken_ShouldReturnUsername() {
        // Given
        String token = tokenProvider.generateAccessToken("testuser");

        // When
        String username = tokenProvider.getUsernameFromToken(token);

        // Then
        assertThat(username).isEqualTo("testuser");
    }

    @Test
    @DisplayName("验证令牌 - 有效令牌")
    void validateToken_WithValidToken_ShouldReturnTrue() {
        // Given
        String token = tokenProvider.generateAccessToken("testuser");

        // When
        boolean isValid = tokenProvider.validateToken(token);

        // Then
        assertThat(isValid).isTrue();
    }

    @Test
    @DisplayName("验证令牌 - 过期令牌")
    void validateToken_WithExpiredToken_ShouldReturnFalse() {
        // Given - 创建一个已过期的令牌
        ReflectionTestUtils.setField(tokenProvider, "jwtExpiration", -1000L);
        tokenProvider.init();
        String expiredToken = tokenProvider.generateAccessToken("testuser");

        // 恢复原始设置
        ReflectionTestUtils.setField(tokenProvider, "jwtExpiration", JWT_EXPIRATION);
        tokenProvider.init();

        // When
        boolean isValid = tokenProvider.validateToken(expiredToken);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    @DisplayName("验证令牌 - 无效签名")
    void validateToken_WithInvalidSignature_ShouldReturnFalse() {
        // Given - 使用不同的密钥创建令牌
        String differentSecret = "differentSecretKeyForJwtTokenProviderTest12345678901234567890";
        String invalidToken = Jwts.builder()
                .setSubject("testuser")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + JWT_EXPIRATION))
                .signWith(Keys.hmacShaKeyFor(differentSecret.getBytes()), io.jsonwebtoken.SignatureAlgorithm.HS256)
                .compact();

        // When
        boolean isValid = tokenProvider.validateToken(invalidToken);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    @DisplayName("验证令牌 - 格式错误的令牌")
    void validateToken_WithMalformedToken_ShouldReturnFalse() {
        // Given
        String malformedToken = "invalid.token.format";

        // When
        boolean isValid = tokenProvider.validateToken(malformedToken);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    @DisplayName("验证令牌 - 空令牌")
    void validateToken_WithEmptyToken_ShouldReturnFalse() {
        // When
        boolean isValid = tokenProvider.validateToken("");

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    @DisplayName("验证令牌 - 不支持的令牌")
    void validateToken_WithUnsupportedToken_ShouldReturnFalse() {
        // Given - 创建一个不支持的令牌格式
        String unsupportedToken = Jwts.builder()
                .setSubject("testuser")
                .compact();

        // When
        boolean isValid = tokenProvider.validateToken(unsupportedToken);

        // Then
        assertThat(isValid).isFalse();
    }

    @Test
    @DisplayName("获取 JWT 过期时间")
    void getJwtExpiration_ShouldReturnExpiration() {
        // When
        long expiration = tokenProvider.getJwtExpiration();

        // Then
        assertThat(expiration).isEqualTo(JWT_EXPIRATION);
    }

    @Test
    @DisplayName("生成令牌 - 包含正确的签发时间和过期时间")
    void generateToken_ShouldContainCorrectDates() {
        // Given
        long beforeGeneration = System.currentTimeMillis();

        // When
        String token = tokenProvider.generateAccessToken("testuser");
        long afterGeneration = System.currentTimeMillis();

        // Then
        Date issuedAt = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(JWT_SECRET.getBytes()))
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getIssuedAt();
        Date expiration = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(JWT_SECRET.getBytes()))
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getExpiration();

        assertThat(issuedAt.getTime()).isBetween(beforeGeneration - 1000, afterGeneration + 1000);
        assertThat(expiration.getTime()).isEqualTo(issuedAt.getTime() + JWT_EXPIRATION);
    }

    @Test
    @DisplayName("生成刷新令牌 - 使用更长的过期时间")
    void generateRefreshToken_ShouldUseLongerExpiration() {
        // Given
        long beforeGeneration = System.currentTimeMillis();

        // When
        String token = tokenProvider.generateRefreshToken("testuser");

        // Then
        Date expiration = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(JWT_SECRET.getBytes()))
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getExpiration();
        Date issuedAt = Jwts.parserBuilder()
                .setSigningKey(Keys.hmacShaKeyFor(JWT_SECRET.getBytes()))
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getIssuedAt();

        long actualExpiration = expiration.getTime() - issuedAt.getTime();
        assertThat(actualExpiration).isEqualTo(REFRESH_EXPIRATION);
    }
}
