package com.superdata.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.superdata.dto.LoginRequest;
import com.superdata.dto.LoginResponse;
import com.superdata.exception.BusinessException;
import com.superdata.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * AuthController 单元测试
 */
@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc
@DisplayName("AuthController 单元测试")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    /**
     * 创建测试LoginResponse
     */
    private LoginResponse createTestLoginResponse(String username) {
        LoginResponse.UserInfo userInfo = LoginResponse.UserInfo.builder()
                .id(1L)
                .username(username)
                .nickname("测试用户")
                .email("test@example.com")
                .avatar("avatar.jpg")
                .roles(Arrays.asList("ADMIN", "USER"))
                .permissions(Arrays.asList("user:list", "user:create"))
                .build();

        return LoginResponse.builder()
                .accessToken("accessToken123")
                .refreshToken("refreshToken123")
                .tokenType("Bearer")
                .expiresIn(3600000L)
                .userInfo(userInfo)
                .build();
    }

    @Nested
    @DisplayName("登录测试")
    class LoginTests {

        @Test
        @DisplayName("正常登录 - 用户名密码正确")
        void login_ValidCredentials_ReturnsSuccess() throws Exception {
            // Given
            LoginRequest request = new LoginRequest();
            request.setUsername("testUser");
            request.setPassword("password123");

            LoginResponse response = createTestLoginResponse("testUser");
            when(authService.login(any(LoginRequest.class))).thenReturn(response);

            // When & Then
            mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("登录成功"))
                    .andExpect(jsonPath("$.data.accessToken").value("accessToken123"))
                    .andExpect(jsonPath("$.data.refreshToken").value("refreshToken123"))
                    .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                    .andExpect(jsonPath("$.data.userInfo.username").value("testUser"))
                    .andExpect(jsonPath("$.data.userInfo.roles").isArray())
                    .andExpect(jsonPath("$.data.userInfo.permissions").isArray());

            verify(authService, times(1)).login(any(LoginRequest.class));
        }

        @Test
        @DisplayName("参数校验 - 用户名为空")
        void login_EmptyUsername_ReturnsBadRequest() throws Exception {
            // Given
            LoginRequest request = new LoginRequest();
            request.setUsername("");
            request.setPassword("password123");

            // When & Then
            mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());

            verify(authService, never()).login(any(LoginRequest.class));
        }

        @Test
        @DisplayName("参数校验 - 密码为空")
        void login_EmptyPassword_ReturnsBadRequest() throws Exception {
            // Given
            LoginRequest request = new LoginRequest();
            request.setUsername("testUser");
            request.setPassword("");

            // When & Then
            mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());

            verify(authService, never()).login(any(LoginRequest.class));
        }

        @Test
        @DisplayName("异常测试 - 用户名或密码错误")
        void login_InvalidCredentials_ReturnsError() throws Exception {
            // Given
            LoginRequest request = new LoginRequest();
            request.setUsername("testUser");
            request.setPassword("wrongPassword");

            when(authService.login(any(LoginRequest.class)))
                    .thenThrow(new BadCredentialsException("用户名或密码错误"));

            // When & Then
            mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.code").value(500));

            verify(authService, times(1)).login(any(LoginRequest.class));
        }
    }

    @Nested
    @DisplayName("刷新Token测试")
    class RefreshTokenTests {

        @Test
        @DisplayName("正常刷新 - RefreshToken有效")
        void refreshToken_ValidToken_ReturnsSuccess() throws Exception {
            // Given
            Map<String, String> request = new HashMap<>();
            request.put("refreshToken", "validRefreshToken");

            LoginResponse response = createTestLoginResponse("testUser");
            when(authService.refreshToken("validRefreshToken")).thenReturn(response);

            // When & Then
            mockMvc.perform(post("/api/auth/refresh")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("刷新成功"))
                    .andExpect(jsonPath("$.data.accessToken").value("accessToken123"))
                    .andExpect(jsonPath("$.data.refreshToken").value("refreshToken123"));

            verify(authService, times(1)).refreshToken("validRefreshToken");
        }

        @Test
        @DisplayName("异常测试 - RefreshToken无效")
        void refreshToken_InvalidToken_ReturnsError() throws Exception {
            // Given
            Map<String, String> request = new HashMap<>();
            request.put("refreshToken", "invalidRefreshToken");

            when(authService.refreshToken("invalidRefreshToken"))
                    .thenThrow(new BusinessException(401, "Refresh token 无效或已过期"));

            // When & Then
            mockMvc.perform(post("/api/auth/refresh")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.code").value(401))
                    .andExpect(jsonPath("$.message").value("Refresh token 无效或已过期"));

            verify(authService, times(1)).refreshToken("invalidRefreshToken");
        }

        @Test
        @DisplayName("边缘情况 - Token为空")
        void refreshToken_EmptyToken_ReturnsError() throws Exception {
            // Given
            Map<String, String> request = new HashMap<>();
            request.put("refreshToken", "");

            when(authService.refreshToken(""))
                    .thenThrow(new BusinessException(401, "Refresh token 无效或已过期"));

            // When & Then
            mockMvc.perform(post("/api/auth/refresh")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.code").value(401));

            verify(authService, times(1)).refreshToken("");
        }

        @Test
        @DisplayName("边缘情况 - 请求中无refreshToken字段")
        void refreshToken_MissingTokenField_ReturnsError() throws Exception {
            // Given
            Map<String, String> request = new HashMap<>();

            when(authService.refreshToken(isNull()))
                    .thenThrow(new BusinessException(401, "Refresh token 无效或已过期"));

            // When & Then
            mockMvc.perform(post("/api/auth/refresh")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.code").value(401));

            verify(authService, times(1)).refreshToken(isNull());
        }
    }

    @Nested
    @DisplayName("获取当前用户信息测试")
    class GetCurrentUserTests {

        @Test
        @DisplayName("正常查询 - 已登录用户")
        @WithMockUser(username = "testUser")
        void getCurrentUser_AuthenticatedUser_ReturnsSuccess() throws Exception {
            // Given
            LoginResponse.UserInfo userInfo = LoginResponse.UserInfo.builder()
                    .id(1L)
                    .username("testUser")
                    .nickname("测试用户")
                    .email("test@example.com")
                    .avatar("avatar.jpg")
                    .roles(Arrays.asList("USER"))
                    .permissions(Arrays.asList("user:view"))
                    .build();

            when(authService.getCurrentUser("testUser")).thenReturn(userInfo);

            // When & Then
            mockMvc.perform(get("/api/auth/me"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.username").value("testUser"))
                    .andExpect(jsonPath("$.data.nickname").value("测试用户"))
                    .andExpect(jsonPath("$.data.roles").isArray())
                    .andExpect(jsonPath("$.data.permissions").isArray());

            verify(authService, times(1)).getCurrentUser("testUser");
        }

        @Test
        @DisplayName("权限测试 - 未登录用户返回401")
        void getCurrentUser_Unauthenticated_ReturnsUnauthorized() throws Exception {
            // When & Then
            mockMvc.perform(get("/api/auth/me"))
                    .andExpect(status().isUnauthorized());

            verify(authService, never()).getRequest(anyString());
        }

        @Test
        @DisplayName("异常测试 - 用户不存在(理论上不会发生但模拟测试")
        @WithMockUser(username = "deletedUser")
        void getCurrentUser_UserNotExists_ReturnsError() throws Exception {
            // Given
            when(authService.getCurrentUser("deletedUser"))
                    .thenThrow(new BusinessException(404, "用户不存在"));

            // When & Then
            mockMvc.perform(get("/api/auth/me"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.code").value(404))
                    .andExpect(jsonPath("$.message").value("用户不存在"));

            verify(authService, times(1)).getCurrentUser("deletedUser");
        }
    }

    @Nested
    @DisplayName("登出测试")
    class LogoutTests {

        @Test
        @DisplayName("正常登出 - 已登录用户")
        @WithMockUser(username = "testUser")
        void logout_AuthenticatedUser_ReturnsSuccess() throws Exception {
            // When & Then
            mockMvc.perform(post("/api/auth/logout")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("登出成功"));
        }

        @Test
        @DisplayName("正常登出 - 未登录用户也能调用")
        void logout_UnauthenticatedUser_ReturnsSuccess() throws Exception {
            // When & Then
            mockMvc.perform(post("/api/auth/logout")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("登出成功"));
        }
    }
}
