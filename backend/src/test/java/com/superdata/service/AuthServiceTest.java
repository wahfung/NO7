package com.superdata.service;

import com.superdata.dto.LoginRequest;
import com.superdata.dto.LoginResponse;
import com.superdata.entity.User;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.UserMapper;
import com.superdata.security.jwt.JwtTokenProvider;
import com.superdata.service.impl.AuthServiceImpl;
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

import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AuthService 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService 单元测试")
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AuthServiceImpl authService;

    /**
     * 创建测试用户
     */
    private User createTestUser(Long id, String username) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setPassword("encodedPassword");
        user.setNickname("测试用户");
        user.setEmail("test@example.com");
        user.setAvatar("avatar.jpg");
        user.setStatus(1);
        return user;
    }

    @Nested
    @DisplayName("登录测试")
    class LoginTests {

        @Test
        @DisplayName("正常登录 - 用户名密码正确")
        void login_ValidCredentials_ReturnsLoginResponse() {
            // Given
            LoginRequest request = new LoginRequest();
            request.setUsername("testUser");
            request.setPassword("password123");

            Authentication authentication = mock(Authentication.class);
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
            when(tokenProvider.generateAccessToken(any(Authentication.class))).thenReturn("accessToken123");
            when(tokenProvider.generateRefreshToken("testUser")).thenReturn("refreshToken123");
            when(tokenProvider.getJwtExpiration()).thenReturn(3600000L);

            User user = createTestUser(1L, "testUser");
            when(userMapper.selectByUsername("testUser")).thenReturn(user);
            when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("ADMIN", "USER"));
            when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Arrays.asList("user:list", "user:create"));

            // When
            LoginResponse response = authService.login(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getAccessToken()).isEqualTo("accessToken123");
            assertThat(response.getRefreshToken()).isEqualTo("refreshToken123");
            assertThat(response.getTokenType()).isEqualTo("Bearer");
            assertThat(response.getExpiresIn()).isEqualTo(3600000L);

            LoginResponse.UserInfo userInfo = response.getUserInfo();
            assertThat(userInfo).isNotNull();
            assertThat(userInfo.getId()).isEqualTo(1L);
            assertThat(userInfo.getUsername()).isEqualTo("testUser");
            assertThat(userInfo.getNickname()).isEqualTo("测试用户");
            assertThat(userInfo.getEmail()).isEqualTo("test@example.com");
            assertThat(userInfo.getAvatar()).isEqualTo("avatar.jpg");
            assertThat(userInfo.getRoles()).containsExactly("ADMIN", "USER");
            assertThat(userInfo.getPermissions()).containsExactly("user:list", "user:create");

            verify(authenticationManager, times(1)).authenticate(any(UsernamePasswordAuthenticationToken.class));
            verify(tokenProvider, times(1)).generateAccessToken(any(Authentication.class));
            verify(tokenProvider, times(1)).generateRefreshToken("testUser");
            verify(userMapper, times(1)).selectByUsername("testUser");
        }

        @Test
        @DisplayName("异常测试 - AuthenticationManager抛出异常")
        void login_AuthenticationFails_ThrowsException() {
            // Given
            LoginRequest request = new LoginRequest();
            request.setUsername("testUser");
            request.setPassword("wrongPassword");

            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .thenThrow(new org.springframework.security.authentication.BadCredentialsException("Bad credentials"));

            // When & Then
            assertThrows(org.springframework.security.authentication.BadCredentialsException.class, () -> authService.login(request));

            verify(authenticationManager, times(1)).authenticate(any(UsernamePasswordAuthenticationToken.class));
            verify(tokenProvider, never()).generateAccessToken(anyString());
            verify(tokenProvider, never()).generateRefreshToken(anyString());
        }

        @Test
        @DisplayName("异常测试 - 用户不存在")
        void login_UserNotExists_ThrowsBusinessException() {
            // Given
            LoginRequest request = new LoginRequest();
            request.setUsername("nonExistentUser");
            request.setPassword("password123");

            Authentication authentication = mock(Authentication.class);
            when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
            when(tokenProvider.generateAccessToken(any(Authentication.class))).thenReturn("accessToken123");
            when(tokenProvider.generateRefreshToken("nonExistentUser")).thenReturn("refreshToken123");
            when(userMapper.selectByUsername("nonExistentUser")).thenReturn(null);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> authService.login(request));
            assertThat(exception.getCode()).isEqualTo(404);
            assertThat(exception.getMessage()).isEqualTo("用户不存在");

            verify(authenticationManager, times(1)).authenticate(any(UsernamePasswordAuthenticationToken.class));
            verify(userMapper, times(1)).selectByUsername("nonExistentUser");
        }
    }

    @Nested
    @DisplayName("刷新Token测试")
    class RefreshTokenTests {

        @Test
        @DisplayName("正常刷新 - RefreshToken有效")
        void refreshToken_ValidRefreshToken_ReturnsNewTokens() {
            // Given
            String refreshToken = "validRefreshToken";
            when(tokenProvider.validateToken(refreshToken)).thenReturn(true);
            when(tokenProvider.getUsernameFromToken(refreshToken)).thenReturn("testUser");
            when(tokenProvider.generateAccessToken("testUser")).thenReturn("newAccessToken123");
            when(tokenProvider.generateRefreshToken("testUser")).thenReturn("newRefreshToken123");
            when(tokenProvider.getJwtExpiration()).thenReturn(3600000L);

            User user = createTestUser(1L, "testUser");
            when(userMapper.selectByUsername("testUser")).thenReturn(user);
            when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Collections.singletonList("USER"));
            when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Collections.singletonList("user:view"));

            // When
            LoginResponse response = authService.refreshToken(refreshToken);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getAccessToken()).isEqualTo("newAccessToken123");
            assertThat(response.getRefreshToken()).isEqualTo("newRefreshToken123");
            assertThat(response.getTokenType()).isEqualTo("Bearer");
            assertThat(response.getExpiresIn()).isEqualTo(3600000L);

            LoginResponse.UserInfo userInfo = response.getUserInfo();
            assertThat(userInfo).isNotNull();
            assertThat(userInfo.getUsername()).isEqualTo("testUser");
            assertThat(userInfo.getRoles()).containsExactly("USER");

            verify(tokenProvider, times(1)).validateToken(refreshToken);
            verify(tokenProvider, times(1)).getUsernameFromToken(refreshToken);
            verify(tokenProvider, times(1)).generateAccessToken("testUser");
            verify(tokenProvider, times(1)).generateRefreshToken("testUser");
        }

        @Test
        @DisplayName("异常测试 - RefreshToken无效")
        void refreshToken_InvalidRefreshToken_ThrowsBusinessException() {
            // Given
            String refreshToken = "invalidRefreshToken";
            when(tokenProvider.validateToken(refreshToken)).thenReturn(false);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> authService.refreshToken(refreshToken));
            assertThat(exception.getCode()).isEqualTo(401);
            assertThat(exception.getMessage()).isEqualTo("Refresh token 无效或已过期");

            verify(tokenProvider, times(1)).validateToken(refreshToken);
            verify(tokenProvider, never()).getUsernameFromToken(anyString());
            verify(tokenProvider, never()).generateAccessToken(anyString());
        }

        @Test
        @DisplayName("异常测试 - Token有效但用户不存在")
        void refreshToken_ValidTokenButUserNotExists_ThrowsBusinessException() {
            // Given
            String refreshToken = "validTokenButUserGone";
            when(tokenProvider.validateToken(refreshToken)).thenReturn(true);
            when(tokenProvider.getUsernameFromToken(refreshToken)).thenReturn("deletedUser");
            when(userMapper.selectByUsername("deletedUser")).thenReturn(null);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> authService.refreshToken(refreshToken));
            assertThat(exception.getCode()).isEqualTo(404);
            assertThat(exception.getMessage()).isEqualTo("用户不存在");

            verify(tokenProvider, times(1)).validateToken(refreshToken);
            verify(tokenProvider, times(1)).getUsernameFromToken(refreshToken);
            verify(userMapper, times(1)).selectByUsername("deletedUser");
        }
    }

    @Nested
    @DisplayName("获取当前用户信息测试")
    class GetCurrentUserTests {

        @Test
        @DisplayName("正常查询 - 用户存在且有角色权限")
        void getCurrentUser_UserExistsWithRoles_ReturnsUserInfo() {
            // Given
            String username = "testUser";
            User user = createTestUser(1L, username);
            when(userMapper.selectByUsername(username)).thenReturn(user);
            when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("ADMIN", "USER"));
            when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Arrays.asList("*:*", "user:*"));

            // When
            LoginResponse.UserInfo userInfo = authService.getCurrentUser(username);

            // Then
            assertThat(userInfo).isNotNull();
            assertThat(userInfo.getId()).isEqualTo(1L);
            assertThat(userInfo.getUsername()).isEqualTo(username);
            assertThat(userInfo.getNickname()).isEqualTo("测试用户");
            assertThat(userInfo.getEmail()).isEqualTo("test@example.com");
            assertThat(userInfo.getAvatar()).isEqualTo("avatar.jpg");
            assertThat(userInfo.getRoles()).containsExactly("ADMIN", "USER");
            assertThat(userInfo.getPermissions()).containsExactly("*:*", "user:*");

            verify(userMapper, times(1)).selectByUsername(username);
            verify(userMapper, times(1)).selectRoleCodesByUserId(1L);
            verify(userMapper, times(1)).selectPermissionsByUserId(1L);
        }

        @Test
        @DisplayName("正常查询 - 用户存在但无角色权限")
        void getCurrentUser_UserExistsWithoutRoles_ReturnsUserInfo() {
            // Given
            String username = "newUser";
            User user = createTestUser(2L, username);
            when(userMapper.selectByUsername(username)).thenReturn(user);
            when(userMapper.selectRoleCodesByUserId(2L)).thenReturn(Collections.emptyList());
            when(userMapper.selectPermissionsByUserId(2L)).thenReturn(Collections.emptyList());

            // When
            LoginResponse.UserInfo userInfo = authService.getCurrentUser(username);

            // Then
            assertThat(userInfo).isNotNull();
            assertThat(userInfo.getId()).isEqualTo(2L);
            assertThat(userInfo.getUsername()).isEqualTo(username);
            assertThat(userInfo.getRoles()).isEmpty();
            assertThat(userInfo.getPermissions()).isEmpty();

            verify(userMapper, times(1)).selectByUsername(username);
            verify(userMapper, times(1)).selectRoleCodesByUserId(2L);
            verify(userMapper, times(1)).selectPermissionsByUserId(2L);
        }

        @Test
        @DisplayName("异常测试 - 用户不存在")
        void getCurrentUser_UserNotExists_ThrowsBusinessException() {
            // Given
            String username = "nonExistentUser";
            when(userMapper.selectByUsername(username)).thenReturn(null);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> authService.getCurrentUser(username));
            assertThat(exception.getCode()).isEqualTo(404);
            assertThat(exception.getMessage()).isEqualTo("用户不存在");

            verify(userMapper, times(1)).selectByUsername(username);
            verify(userMapper, never()).selectRoleCodesByUserId(anyLong());
            verify(userMapper, never()).selectPermissionsByUserId(anyLong());
        }
    }
}
