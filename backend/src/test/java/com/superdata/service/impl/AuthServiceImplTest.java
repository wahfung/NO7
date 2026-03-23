package com.superdata.service.impl;

import com.superdata.dto.LoginRequest;
import com.superdata.dto.LoginResponse;
import com.superdata.entity.User;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.UserMapper;
import com.superdata.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("认证服务实现类测试")
class AuthServiceImplTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AuthServiceImpl authService;

    private User testUser;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setPassword("encodedPassword");
        testUser.setNickname("测试用户");
        testUser.setEmail("test@example.com");
        testUser.setStatus(1);
        testUser.setCreatedAt(LocalDateTime.now());
        testUser.setUpdatedAt(LocalDateTime.now());

        loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("password123");
    }

    @Nested
    @DisplayName("用户登录测试")
    class LoginTests {

        @Test
        @DisplayName("正常登录 - 用户名密码正确")
        void login_WithValidCredentials_ShouldReturnLoginResponse() {
            Authentication authentication = mock(Authentication.class);
            when(authentication.getName()).thenReturn("testuser");
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenReturn(authentication);
            when(tokenProvider.generateAccessToken(any(Authentication.class))).thenReturn("accessToken");
            when(tokenProvider.generateRefreshToken(anyString())).thenReturn("refreshToken");
            when(tokenProvider.getJwtExpiration()).thenReturn(3600L);
            when(userMapper.selectByUsername("testuser")).thenReturn(testUser);
            when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("ROLE_USER"));
            when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Arrays.asList("user:list"));

            LoginResponse result = authService.login(loginRequest);

            assertThat(result).isNotNull();
            assertThat(result.getAccessToken()).isEqualTo("accessToken");
            assertThat(result.getRefreshToken()).isEqualTo("refreshToken");
            assertThat(result.getTokenType()).isEqualTo("Bearer");
            assertThat(result.getExpiresIn()).isEqualTo(3600L);
            assertThat(result.getUserInfo()).isNotNull();
            assertThat(result.getUserInfo().getUsername()).isEqualTo("testuser");
            assertThat(result.getUserInfo().getRoles()).contains("ROLE_USER");
            assertThat(result.getUserInfo().getPermissions()).contains("user:list");
        }

        @Test
        @DisplayName("登录失败 - 用户不存在")
        void login_WhenUserNotExists_ShouldThrowException() {
            when(userMapper.selectByUsername("testuser")).thenReturn(null);

            Authentication authentication = mock(Authentication.class);
            when(authentication.getName()).thenReturn("testuser");
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenReturn(authentication);
            when(tokenProvider.generateAccessToken(any(Authentication.class))).thenReturn("accessToken");
            when(tokenProvider.generateRefreshToken(anyString())).thenReturn("refreshToken");
            when(tokenProvider.getJwtExpiration()).thenReturn(3600L);

            assertThatThrownBy(() -> authService.login(loginRequest))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("用户不存在");
        }

        @Test
        @DisplayName("登录失败 - 用户已被禁用")
        void login_WhenUserIsDisabled_ShouldThrowException() {
            testUser.setStatus(0);
            when(userMapper.selectByUsername("testuser")).thenReturn(testUser);

            Authentication authentication = mock(Authentication.class);
            when(authentication.getName()).thenReturn("testuser");
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenReturn(authentication);
            when(tokenProvider.generateAccessToken(any(Authentication.class))).thenReturn("accessToken");
            when(tokenProvider.generateRefreshToken(anyString())).thenReturn("refreshToken");
            when(tokenProvider.getJwtExpiration()).thenReturn(3600L);

            LoginResponse result = authService.login(loginRequest);

            assertThat(result).isNotNull();
            assertThat(result.getUserInfo()).isNotNull();
        }
    }

    @Nested
    @DisplayName("刷新Token测试")
    class RefreshTokenTests {

        @Test
        @DisplayName("正常刷新Token")
        void refreshToken_WithValidToken_ShouldReturnNewTokens() {
            String refreshToken = "validRefreshToken";
            when(tokenProvider.validateToken(refreshToken)).thenReturn(true);
            when(tokenProvider.getUsernameFromToken(refreshToken)).thenReturn("testuser");
            when(tokenProvider.generateAccessToken("testuser")).thenReturn("newAccessToken");
            when(tokenProvider.generateRefreshToken("testuser")).thenReturn("newRefreshToken");
            when(tokenProvider.getJwtExpiration()).thenReturn(3600L);
            when(userMapper.selectByUsername("testuser")).thenReturn(testUser);
            when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("ROLE_USER"));
            when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Arrays.asList("user:list"));

            LoginResponse result = authService.refreshToken(refreshToken);

            assertThat(result).isNotNull();
            assertThat(result.getAccessToken()).isEqualTo("newAccessToken");
            assertThat(result.getRefreshToken()).isEqualTo("newRefreshToken");
            assertThat(result.getUserInfo()).isNotNull();
        }

        @Test
        @DisplayName("刷新Token失败 - Token无效")
        void refreshToken_WithInvalidToken_ShouldThrowException() {
            String refreshToken = "invalidRefreshToken";
            when(tokenProvider.validateToken(refreshToken)).thenReturn(false);

            assertThatThrownBy(() -> authService.refreshToken(refreshToken))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(401));
        }

        @Test
        @DisplayName("刷新Token失败 - Token已过期")
        void refreshToken_WithExpiredToken_ShouldThrowException() {
            String refreshToken = "expiredRefreshToken";
            when(tokenProvider.validateToken(refreshToken)).thenReturn(false);

            assertThatThrownBy(() -> authService.refreshToken(refreshToken))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Refresh token 无效或已过期");
        }

        @Test
        @DisplayName("刷新Token失败 - 用户不存在")
        void refreshToken_WhenUserNotExists_ShouldThrowException() {
            String refreshToken = "validRefreshToken";
            when(tokenProvider.validateToken(refreshToken)).thenReturn(true);
            when(tokenProvider.getUsernameFromToken(refreshToken)).thenReturn("nonexistent");
            when(userMapper.selectByUsername("nonexistent")).thenReturn(null);

            assertThatThrownBy(() -> authService.refreshToken(refreshToken))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(e -> assertThat(((BusinessException) e).getCode()).isEqualTo(404));
        }
    }

    @Nested
    @DisplayName("获取当前用户信息测试")
    class GetCurrentUserTests {

        @Test
        @DisplayName("正常获取当前用户信息")
        void getCurrentUser_WithValidUsername_ShouldReturnUserInfo() {
            when(userMapper.selectByUsername("testuser")).thenReturn(testUser);
            when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("ROLE_USER", "ROLE_ADMIN"));
            when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Arrays.asList("user:list", "user:create"));

            LoginResponse.UserInfo result = authService.getCurrentUser("testuser");

            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getUsername()).isEqualTo("testuser");
            assertThat(result.getNickname()).isEqualTo("测试用户");
            assertThat(result.getEmail()).isEqualTo("test@example.com");
            assertThat(result.getRoles()).containsExactly("ROLE_USER", "ROLE_ADMIN");
            assertThat(result.getPermissions()).containsExactly("user:list", "user:create");
        }

        @Test
        @DisplayName("获取用户信息失败 - 用户不存在")
        void getCurrentUser_WhenUserNotExists_ShouldThrowException() {
            when(userMapper.selectByUsername("nonexistent")).thenReturn(null);

            assertThatThrownBy(() -> authService.getCurrentUser("nonexistent"))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("用户不存在");
        }

        @Test
        @DisplayName("获取用户信息 - 用户无角色和权限")
        void getCurrentUser_WithNoRolesAndPermissions_ShouldReturnEmptyLists() {
            when(userMapper.selectByUsername("testuser")).thenReturn(testUser);
            when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Collections.emptyList());
            when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Collections.emptyList());

            LoginResponse.UserInfo result = authService.getCurrentUser("testuser");

            assertThat(result).isNotNull();
            assertThat(result.getRoles()).isEmpty();
            assertThat(result.getPermissions()).isEmpty();
        }
    }
}
