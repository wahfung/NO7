package com.superdata.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.superdata.dto.LoginRequest;
import com.superdata.dto.LoginResponse;
import com.superdata.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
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

        LoginResponse.UserInfo userInfo = LoginResponse.UserInfo.builder()
                .id(1L)
                .username("testuser")
                .nickname("测试用户")
                .email("test@example.com")
                .roles(Arrays.asList("USER"))
                .permissions(Arrays.asList("user:list"))
                .build();

        loginResponse = LoginResponse.builder()
                .accessToken("accessToken123")
                .refreshToken("refreshToken456")
                .tokenType("Bearer")
                .expiresIn(3600000L)
                .userInfo(userInfo)
                .build();
    }

    @Test
    @DisplayName("用户登录 - 正常流程")
    void login_WithValidCredentials_ShouldReturnToken() throws Exception {
        // Given
        when(authService.login(any(LoginRequest.class))).thenReturn(loginResponse);

        // When & Then
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("登录成功"))
                .andExpect(jsonPath("$.data.accessToken").value("accessToken123"))
                .andExpect(jsonPath("$.data.refreshToken").value("refreshToken456"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.userInfo.username").value("testuser"));
    }

    @Test
    @DisplayName("用户登录 - 用户名不能为空")
    void login_WithEmptyUsername_ShouldReturnBadRequest() throws Exception {
        // Given
        loginRequest.setUsername("");

        // When & Then
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("用户登录 - 密码不能为空")
    void login_WithEmptyPassword_ShouldReturnBadRequest() throws Exception {
        // Given
        loginRequest.setPassword("");

        // When & Then
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("刷新Token - 正常流程")
    void refreshToken_WithValidToken_ShouldReturnNewTokens() throws Exception {
        // Given
        Map<String, String> request = new HashMap<>();
        request.put("refreshToken", "validRefreshToken");

        when(authService.refreshToken(anyString())).thenReturn(loginResponse);

        // When & Then
        mockMvc.perform(post("/api/auth/refresh")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("刷新成功"))
                .andExpect(jsonPath("$.data.accessToken").value("accessToken123"));
    }

    @Test
    @DisplayName("获取当前用户信息 - 正常流程")
    @WithMockUser(username = "testuser")
    void getCurrentUser_WithAuthenticatedUser_ShouldReturnUserInfo() throws Exception {
        // Given
        when(authService.getCurrentUser("testuser")).thenReturn(loginResponse.getUserInfo());

        // When & Then
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value("testuser"))
                .andExpect(jsonPath("$.data.nickname").value("测试用户"));
    }

    @Test
    @DisplayName("用户登出 - 正常流程")
    @WithMockUser
    void logout_WithAuthenticatedUser_ShouldReturnSuccess() throws Exception {
        // When & Then
        mockMvc.perform(post("/api/auth/logout")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("登出成功"));
    }
}
