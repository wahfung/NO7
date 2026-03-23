package com.superdata.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.superdata.common.PageResult;
import com.superdata.dto.PageQuery;
import com.superdata.dto.UserDTO;
import com.superdata.entity.User;
import com.superdata.mapper.UserRoleMapper;
import com.superdata.service.UserService;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@DisplayName("用户控制器测试")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @MockBean
    private UserRoleMapper userRoleMapper;

    private User user;
    private UserDTO userDTO;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setNickname("测试用户");
        user.setEmail("test@example.com");
        user.setPhone("13800138000");
        user.setStatus(1);

        userDTO = new UserDTO();
        userDTO.setUsername("testuser");
        userDTO.setPassword("password123");
        userDTO.setNickname("测试用户");
        userDTO.setEmail("test@example.com");
        userDTO.setPhone("13800138000");
        userDTO.setStatus(1);
    }

    @Test
    @DisplayName("获取用户分页列表 - 正常流程")
    @WithMockUser(authorities = "user:list")
    void list_WithValidQuery_ShouldReturnPageResult() throws Exception {
        // Given
        PageResult<User> pageResult = new PageResult<>();
        pageResult.setRecords(Arrays.asList(user));
        pageResult.setTotal(1L);
        pageResult.setCurrent(1L);
        pageResult.setPages(1L);
        pageResult.setSize(10L);

        when(userService.getPage(any(PageQuery.class))).thenReturn(pageResult);

        // When & Then
        mockMvc.perform(get("/api/users")
                        .param("page", "1")
                        .param("size", "10")
                        .param("keyword", "test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].username").value("testuser"));
    }

    @Test
    @DisplayName("获取用户分页列表 - 无权限")
    @WithMockUser(authorities = "other:permission")
    void list_WithoutPermission_ShouldReturnForbidden() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("获取用户详情 - 正常流程")
    @WithMockUser(authorities = "user:list")
    void get_WithValidId_ShouldReturnUser() throws Exception {
        // Given
        when(userService.getById(1L)).thenReturn(user);
        when(userRoleMapper.selectRoleIdsByUserId(1L)).thenReturn(Arrays.asList(1L, 2L));

        // When & Then
        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.username").value("testuser"))
                .andExpect(jsonPath("$.data.password").doesNotExist());
    }

    @Test
    @DisplayName("获取用户详情 - 用户不存在")
    @WithMockUser(authorities = "user:list")
    void get_WithNonExistentId_ShouldReturnNull() throws Exception {
        // Given
        when(userService.getById(999L)).thenReturn(null);

        // When & Then
        mockMvc.perform(get("/api/users/999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    @DisplayName("获取用户角色ID列表 - 正常流程")
    @WithMockUser(authorities = "user:list")
    void getUserRoles_WithValidId_ShouldReturnRoleIds() throws Exception {
        // Given
        when(userRoleMapper.selectRoleIdsByUserId(1L)).thenReturn(Arrays.asList(1L, 2L));

        // When & Then
        mockMvc.perform(get("/api/users/1/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0]").value(1))
                .andExpect(jsonPath("$.data[1]").value(2));
    }

    @Test
    @DisplayName("创建用户 - 正常流程")
    @WithMockUser(authorities = "user:create")
    void create_WithValidData_ShouldReturnCreatedUser() throws Exception {
        // Given
        when(userService.createUser(any(UserDTO.class))).thenReturn(user);

        // When & Then
        mockMvc.perform(post("/api/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("用户创建成功"))
                .andExpect(jsonPath("$.data.username").value("testuser"));
    }

    @Test
    @DisplayName("创建用户 - 用户名不能为空")
    @WithMockUser(authorities = "user:create")
    void create_WithEmptyUsername_ShouldReturnBadRequest() throws Exception {
        // Given
        userDTO.setUsername("");

        // When & Then
        mockMvc.perform(post("/api/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("创建用户 - 用户名长度不足")
    @WithMockUser(authorities = "user:create")
    void create_WithShortUsername_ShouldReturnBadRequest() throws Exception {
        // Given
        userDTO.setUsername("ab");

        // When & Then
        mockMvc.perform(post("/api/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("创建用户 - 邮箱格式错误")
    @WithMockUser(authorities = "user:create")
    void create_WithInvalidEmail_ShouldReturnBadRequest() throws Exception {
        // Given
        userDTO.setEmail("invalid-email");

        // When & Then
        mockMvc.perform(post("/api/users")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("更新用户 - 正常流程")
    @WithMockUser(authorities = "user:update")
    void update_WithValidData_ShouldReturnUpdatedUser() throws Exception {
        // Given
        user.setNickname("更新后的昵称");
        when(userService.updateUser(eq(1L), any(UserDTO.class))).thenReturn(user);

        userDTO.setNickname("更新后的昵称");

        // When & Then
        mockMvc.perform(put("/api/users/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("用户更新成功"))
                .andExpect(jsonPath("$.data.nickname").value("更新后的昵称"));
    }

    @Test
    @DisplayName("删除用户 - 正常流程")
    @WithMockUser(authorities = "user:delete")
    void delete_WithValidId_ShouldReturnSuccess() throws Exception {
        // Given
        doNothing().when(userService).deleteUser(1L);

        // When & Then
        mockMvc.perform(delete("/api/users/1")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("用户删除成功"));
    }

    @Test
    @DisplayName("更新用户角色 - 正常流程")
    @WithMockUser(authorities = "user:update")
    void updateRoles_WithValidData_ShouldReturnSuccess() throws Exception {
        // Given
        doNothing().when(userService).updateUserRoles(eq(1L), anyList());

        Map<String, Object> request = new HashMap<>();
        request.put("roleIds", Arrays.asList(1L, 2L));

        // When & Then
        mockMvc.perform(put("/api/users/1/roles")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("用户角色更新成功"));
    }

    @Test
    @DisplayName("更新用户状态 - 正常流程")
    @WithMockUser(authorities = "user:update")
    void updateStatus_WithValidData_ShouldReturnSuccess() throws Exception {
        // Given
        doNothing().when(userService).updateStatus(1L, 0);

        Map<String, Integer> request = new HashMap<>();
        request.put("status", 0);

        // When & Then
        mockMvc.perform(put("/api/users/1/status")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("用户状态更新成功"));
    }
}
