package com.superdata.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.superdata.common.Result;
import com.superdata.dto.LoginRequest;
import com.superdata.dto.LoginResponse;
import com.superdata.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@DisplayName("认证控制器测试")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    private LoginRequest loginRequest;
    private LoginResponse loginResponse;

    @BeforeEach
    void setUp() {
        loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("password123");

        loginResponse = LoginResponse.builder()
                .accessToken("accessToken")
                .refreshToken("refreshToken")
                .tokenType("Bearer")
                .expiresIn(3600L)
                .userInfo(LoginResponse.UserInfo.builder()
                        .id(1L)
                        .username("testuser")
                        .nickname("测试用户")
                        .email("test@example.com")
                        .roles(Arrays.asList("ROLE_USER"))
                        .permissions(Arrays.asList("user:list"))
                        .build())
                .build();
    }

    @Nested
    @DisplayName("用户登录测试")
    class LoginTests {

        @Test
        @DisplayName("正常登录")
        void login_WithValidCredentials_ShouldReturnLoginResponse() throws Exception {
            when(authService.login(any(LoginRequest.class))).thenReturn(loginResponse);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(loginRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("登录成功"))
                    .andExpect(jsonPath("$.data.accessToken").value("accessToken"))
                    .andExpect(jsonPath("$.data.refreshToken").value("refreshToken"))
                    .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                    .andExpect(jsonPath("$.data.userInfo.username").value("testuser"));

            verify(authService).login(any(LoginRequest.class));
        }

        @Test
        @DisplayName("登录失败 - 用户名为空")
        void login_WithBlankUsername_ShouldReturn400() throws Exception {
            loginRequest.setUsername("");

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(loginRequest)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("登录失败 - 密码为空")
        void login_WithBlankPassword_ShouldReturn400() throws Exception {
            loginRequest.setPassword("");

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(loginRequest)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("刷新Token测试")
    class RefreshTests {

        @Test
        @DisplayName("正常刷新Token")
        void refresh_WithValidToken_ShouldReturnNewTokens() throws Exception {
            when(authService.refreshToken("refreshToken")).thenReturn(loginResponse);

            mockMvc.perform(post("/api/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\": \"refreshToken\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("刷新成功"))
                    .andExpect(jsonPath("$.data.accessToken").value("accessToken"));

            verify(authService).refreshToken("refreshToken");
        }

        @Test
        @DisplayName("刷新Token失败 - Token为空")
        void refresh_WithBlankToken_ShouldReturn400() throws Exception {
            mockMvc.perform(post("/api/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\": \"\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("获取当前用户信息测试")
    class GetCurrentUserTests {

        @Test
        @WithMockUser(username = "testuser")
        @DisplayName("正常获取当前用户信息")
        void getCurrentUser_ShouldReturnUserInfo() throws Exception {
            when(authService.getCurrentUser("testuser")).thenReturn(loginResponse.getUserInfo());

            mockMvc.perform(get("/api/auth/me"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.username").value("testuser"))
                    .andExpect(jsonPath("$.data.nickname").value("测试用户"))
                    .andExpect(jsonPath("$.data.email").value("test@example.com"));

            verify(authService).getCurrentUser("testuser");
        }

        @Test
        @DisplayName("获取当前用户信息 - 未登录")
        void getCurrentUser_WithoutLogin_ShouldReturn401() throws Exception {
            mockMvc.perform(get("/api/auth/me"))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("用户登出测试")
    class LogoutTests {

        @Test
        @WithMockUser(username = "testuser")
        @DisplayName("正常登出")
        void logout_ShouldClearSecurityContext() throws Exception {
            mockMvc.perform(post("/api/auth/logout"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("登出成功"));
        }

        @Test
        @DisplayName("登出 - 未登录")
        void logout_WithoutLogin_ShouldReturn401() throws Exception {
            mockMvc.perform(post("/api/auth/logout"))
                    .andExpect(status().isUnauthorized());
        }
    }
}
