package com.superdata.service.impl;

import com.superdata.dto.LoginRequest;
import com.superdata.dto.LoginResponse;
import com.superdata.entity.User;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.UserMapper;
import com.superdata.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("认证服务实现层测试")
class AuthServiceImplTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private UserMapper userMapper;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AuthServiceImpl authService;

    private LoginRequest loginRequest;
    private User user;

    @BeforeEach
    void setUp() {
        loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("password123");

        user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setNickname("测试用户");
        user.setEmail("test@example.com");
        user.setAvatar("avatar.jpg");
    }

    @Test
    @DisplayName("用户登录 - 正常流程")
    void login_WithValidCredentials_ShouldReturnLoginResponse() {
        // Given
        List<SimpleGrantedAuthority> authorities = Arrays.asList(
                new SimpleGrantedAuthority("ROLE_USER"),
                new SimpleGrantedAuthority("user:list")
        );

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(
                new org.springframework.security.core.userdetails.User(
                        "testuser", "password", authorities
                )
        );
        when(tokenProvider.generateAccessToken(any(Authentication.class))).thenReturn("accessToken");
        when(tokenProvider.generateRefreshToken("testuser")).thenReturn("refreshToken");
        when(tokenProvider.getJwtExpiration()).thenReturn(3600000L);
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("USER"));
        when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Arrays.asList("user:list", "user:create"));

        // When
        LoginResponse result = authService.login(loginRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getAccessToken()).isEqualTo("accessToken");
        assertThat(result.getRefreshToken()).isEqualTo("refreshToken");
        assertThat(result.getTokenType()).isEqualTo("Bearer");
        assertThat(result.getExpiresIn()).isEqualTo(3600000L);
        assertThat(result.getUserInfo()).isNotNull();
        assertThat(result.getUserInfo().getUsername()).isEqualTo("testuser");
        assertThat(result.getUserInfo().getRoles()).contains("USER");
        assertThat(result.getUserInfo().getPermissions()).contains("user:list", "user:create");
    }

    @Test
    @DisplayName("用户登录 - 认证失败")
    void login_WithInvalidCredentials_ShouldThrowException() {
        // Given
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("用户名或密码错误"));

        // When & Then
        assertThatThrownBy(() -> authService.login(loginRequest))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("用户名或密码错误");
    }

    @Test
    @DisplayName("刷新Token - 正常流程")
    void refreshToken_WithValidToken_ShouldReturnNewTokens() {
        // Given
        String refreshToken = "validRefreshToken";

        when(tokenProvider.validateToken(refreshToken)).thenReturn(true);
        when(tokenProvider.getUsernameFromToken(refreshToken)).thenReturn("testuser");
        when(tokenProvider.generateAccessToken("testuser")).thenReturn("newAccessToken");
        when(tokenProvider.generateRefreshToken("testuser")).thenReturn("newRefreshToken");
        when(tokenProvider.getJwtExpiration()).thenReturn(3600000L);
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("USER"));
        when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Arrays.asList("user:list"));

        // When
        LoginResponse result = authService.refreshToken(refreshToken);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getAccessToken()).isEqualTo("newAccessToken");
        assertThat(result.getRefreshToken()).isEqualTo("newRefreshToken");
        assertThat(result.getUserInfo()).isNotNull();
        assertThat(result.getUserInfo().getUsername()).isEqualTo("testuser");
    }

    @Test
    @DisplayName("刷新Token - Token无效")
    void refreshToken_WithInvalidToken_ShouldThrowException() {
        // Given
        String invalidToken = "invalidToken";
        when(tokenProvider.validateToken(invalidToken)).thenReturn(false);

        // When & Then
        assertThatThrownBy(() -> authService.refreshToken(invalidToken))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Refresh token 无效或已过期");
    }

    @Test
    @DisplayName("刷新Token - Token过期")
    void refreshToken_WithExpiredToken_ShouldThrowException() {
        // Given
        String expiredToken = "expiredToken";
        when(tokenProvider.validateToken(expiredToken)).thenReturn(false);

        // When & Then
        assertThatThrownBy(() -> authService.refreshToken(expiredToken))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Refresh token 无效或已过期");
    }

    @Test
    @DisplayName("获取当前用户信息 - 正常流程")
    void getCurrentUser_WithValidUsername_ShouldReturnUserInfo() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("USER", "ADMIN"));
        when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Arrays.asList("user:list", "user:create", "user:delete"));

        // When
        LoginResponse.UserInfo result = authService.getCurrentUser("testuser");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUsername()).isEqualTo("testuser");
        assertThat(result.getNickname()).isEqualTo("测试用户");
        assertThat(result.getEmail()).isEqualTo("test@example.com");
        assertThat(result.getAvatar()).isEqualTo("avatar.jpg");
        assertThat(result.getRoles()).hasSize(2).contains("USER", "ADMIN");
        assertThat(result.getPermissions()).hasSize(3).contains("user:list", "user:create", "user:delete");
    }

    @Test
    @DisplayName("获取当前用户信息 - 用户不存在")
    void getCurrentUser_UserNotExists_ShouldThrowException() {
        // Given
        when(userMapper.selectByUsername("nonexistent")).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> authService.getCurrentUser("nonexistent"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户不存在");
    }

    @Test
    @DisplayName("获取当前用户信息 - 用户无角色和权限")
    void getCurrentUser_UserWithoutRolesAndPermissions_ShouldReturnUserInfo() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Collections.emptyList());
        when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Collections.emptyList());

        // When
        LoginResponse.UserInfo result = authService.getCurrentUser("testuser");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getRoles()).isEmpty();
        assertThat(result.getPermissions()).isEmpty();
    }
}
