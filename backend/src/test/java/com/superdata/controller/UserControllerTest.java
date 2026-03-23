package com.superdata.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.superdata.common.PageResult;
import com.superdata.common.Result;
import com.superdata.dto.UserDTO;
import com.superdata.entity.User;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.UserRoleMapper;
import com.superdata.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * UserController 单元测试
 */
@WebMvcTest(UserController.class)
@AutoConfigureMockMvc
@DisplayName("UserController 单元测试")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @MockBean
    private UserRoleMapper userRoleMapper;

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
        user.setPhone("13800138000");
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        return user;
    }

    /**
     * 创建测试UserDTO
     */
    private UserDTO createTestUserDTO(String username) {
        UserDTO dto = new UserDTO();
        dto.setUsername(username);
        dto.setPassword("password123");
        dto.setNickname("测试用户");
        dto.setEmail("test@example.com");
        dto.setPhone("13800138000");
        dto.setStatus(1);
        dto.setRoleIds(Arrays.asList(1L, 2L));
        return dto;
    }

    @Nested
    @DisplayName("获取用户列表测试")
    class ListUsersTests {

        @Test
        @DisplayName("正常查询 - 有权限")
        @WithMockUser(authorities = "user:list")
        void list_WithAuthority_ReturnsSuccess() throws Exception {
            // Given
            User user1 = createTestUser(1L, "user1");
            User user2 = createTestUser(2L, "user2");
            
            PageResult<User> pageResult = new PageResult<>();
            pageResult.setRecords(Arrays.asList(user1, user2));
            pageResult.setTotal(2L);
            pageResult.setCurrent(1L);
            pageResult.setPages(1L);
            pageResult.setSize(10L);

            when(userService.getPage(any())).thenReturn(pageResult);

            // When & Then
            mockMvc.perform(get("/api/users")
                            .param("page", "1")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.records").isArray())
                    .andExpect(jsonPath("$.data.records.length()").value(2))
                    .andExpect(jsonPath("$.data.total").value(2));

            verify(userService, times(1)).getPage(any());
        }

        @Test
        @DisplayName("权限测试 - 无权限返回403")
        @WithMockUser(authorities = "other:permission")
        void list_WithoutAuthority_ReturnsForbidden() throws Exception {
            // When & Then
            mockMvc.perform(get("/api/users"))
                    .andExpect(status().isForbidden());

            verify(userService, never()).getPage(any());
        }
    }

    @Nested
    @DisplayName("获取用户详情测试")
    class GetUserTests {

        @Test
        @DisplayName("正常查询 - 用户存在")
        @WithMockUser(authorities = "user:list")
        void get_UserExists_ReturnsSuccess() throws Exception {
            // Given
            Long userId = 1L;
            User user = createTestUser(userId, "testUser");
            when(userService.getById(userId)).thenReturn(user);
            when(userRoleMapper.selectRoleIdsByUserId(userId)).thenReturn(Arrays.asList(1L, 2L));

            // When & Then
            mockMvc.perform(get("/api/users/{id}", userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.id").value(1))
                    .andExpect(jsonPath("$.data.username").value("testUser"))
                    .andExpect(jsonPath("$.data.password").doesNotExist());

            verify(userService, times(1)).getById(userId);
            verify(userRoleMapper, times(1)).selectRoleIdsByUserId(userId);
        }

        @Test
        @DisplayName("正常查询 - 用户不存在")
        @WithMockUser(authorities = "user:list")
        void get_UserNotExists_ReturnsNullData() throws Exception {
            // Given
            Long userId = 999L;
            when(userService.getById(userId)).thenReturn(null);

            // When & Then
            mockMvc.perform(get("/api/users/{id}", userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data").isEmpty());

            verify(userService, times(1)).getById(userId);
            verify(userRoleMapper, never()).selectRoleIdsByUserId(anyLong());
        }
    }

    @Nested
    @DisplayName("创建用户测试")
    class CreateUserTests {

        @Test
        @DisplayName("正常创建 - 数据有效")
        @WithMockUser(authorities = "user:create")
        void create_ValidData_ReturnsSuccess() throws Exception {
            // Given
            UserDTO dto = createTestUserDTO("newUser");
            User createdUser = createTestUser(1L, "newUser");
            when(userService.createUser(any(UserDTO.class))).thenReturn(createdUser);

            // When & Then
            mockMvc.perform(post("/api/users")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("用户创建成功"))
                    .andExpect(jsonPath("$.data.id").value(1))
                    .andExpect(jsonPath("$.data.username").value("newUser"));

            verify(userService, times(1)).createUser(any(UserDTO.class));
        }

        @Test
        @DisplayName("参数校验 - 用户名为空")
        @WithMockUser(authorities = "user:create")
        void create_EmptyUsername_ReturnsBadRequest() throws Exception {
            // Given
            UserDTO dto = createTestUserDTO("newUser");
            dto.setUsername("");

            // When & Then
            mockMvc.perform(post("/api/users")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isBadRequest());

            verify(userService, never()).createUser(any(UserDTO.class));
        }

        @Test
        @DisplayName("异常测试 - 用户名已存在")
        @WithMockUser(authorities = "user:create")
        void create_UsernameExists_ReturnsError() throws Exception {
            // Given
            UserDTO dto = createTestUserDTO("existingUser");
            when(userService.createUser(any(UserDTO.class)))
                    .thenThrow(new BusinessException("用户名已存在"));

            // When & Then
            mockMvc.perform(post("/api/users")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("用户名已存在"));

            verify(userService, times(1)).createUser(any(UserDTO.class));
        }
    }

    @Nested
    @DisplayName("更新用户测试")
    class UpdateUserTests {

        @Test
        @DisplayName("正常更新 - 数据有效")
        @WithMockUser(authorities = "user:update")
        void update_ValidData_ReturnsSuccess() throws Exception {
            // Given
            Long userId = 1L;
            UserDTO dto = createTestUserDTO("updatedUser");
            User updatedUser = createTestUser(userId, "updatedUser");
            when(userService.updateUser(eq(userId), any(UserDTO.class))).thenReturn(updatedUser);

            // When & Then
            mockMvc.perform(put("/api/users/{id}", userId)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("用户更新成功"))
                    .andExpect(jsonPath("$.data.id").value(1))
                    .andExpect(jsonPath("$.data.username").value("updatedUser"));

            verify(userService, times(1)).updateUser(eq(userId), any(UserDTO.class));
        }

        @Test
        @DisplayName("异常测试 - 用户不存在")
        @WithMockUser(authorities = "user:update")
        void update_UserNotExists_ReturnsError() throws Exception {
            // Given
            Long userId = 999L;
            UserDTO dto = createTestUserDTO("testUser");
            when(userService.updateUser(eq(userId), any(UserDTO.class)))
                    .thenThrow(new BusinessException("用户不存在"));

            // When & Then
            mockMvc.perform(put("/api/users/{id}", userId)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("用户不存在"));

            verify(userService, times(1)).updateUser(eq(userId), any(UserDTO.class));
        }
    }

    @Nested
    @DisplayName("删除用户测试")
    class DeleteUserTests {

        @Test
        @DisplayName("正常删除 - 用户存在")
        @WithMockUser(authorities = "user:delete")
        void delete_UserExists_ReturnsSuccess() throws Exception {
            // Given
            Long userId = 1L;
            doNothing().when(userService).deleteUser(userId);

            // When & Then
            mockMvc.perform(delete("/api/users/{id}", userId)
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("用户删除成功"));

            verify(userService, times(1)).deleteUser(userId);
        }

        @Test
        @DisplayName("异常测试 - 不能删除管理员")
        @WithMockUser(authorities = "user:delete")
        void delete_AdminUser_ReturnsError() throws Exception {
            // Given
            Long userId = 1L;
            doThrow(new BusinessException("不能删除管理员账户")).when(userService).deleteUser(userId);

            // When & Then
            mockMvc.perform(delete("/api/users/{id}", userId)
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("不能删除管理员账户"));

            verify(userService, times(1)).deleteUser(userId);
        }
    }

    @Nested
    @DisplayName("更新用户角色测试")
    class UpdateUserRolesTests {

        @Test
        @DisplayName("正常更新 - 角色列表有效")
        @WithMockUser(authorities = "user:update")
        void updateRoles_ValidData_ReturnsSuccess() throws Exception {
            // Given
            Long userId = 1L;
            Map<String, Object> request = new HashMap<>();
            request.put("roleIds", Arrays.asList(1L, 2L, 3L));

            doNothing().when(userService).updateUserRoles(eq(userId), anyList());

            // When & Then
            mockMvc.perform(put("/api/users/{id}/roles", userId)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("用户角色更新成功"));

            verify(userService, times(1)).updateUserRoles(eq(userId), anyList());
        }

        @Test
        @DisplayName("正常更新 - 清空角色")
        @WithMockUser(authorities = "user:update")
        void updateRoles_EmptyRoles_ReturnsSuccess() throws Exception {
            // Given
            Long userId = 1L;
            Map<String, Object> request = new HashMap<>();
            request.put("roleIds", Collections.emptyList());

            doNothing().when(userService).updateUserRoles(eq(userId), anyList());

            // When & Then
            mockMvc.perform(put("/api/users/{id}/roles", userId)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("用户角色更新成功"));

            verify(userService, times(1)).updateUserRoles(eq(userId), anyList());
        }
    }

    @Nested
    @DisplayName("更新用户状态测试")
    class UpdateUserStatusTests {

        @Test
        @DisplayName("正常更新 - 禁用用户")
        @WithMockUser(authorities = "user:update")
        void updateStatus_DisableUser_ReturnsSuccess() throws Exception {
            // Given
            Long userId = 1L;
            Map<String, Object> request = new HashMap<>();
            request.put("status", 0);

            doNothing().when(userService).updateStatus(userId, 0);

            // When & Then
            mockMvc.perform(put("/api/users/{id}/status", userId)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value("用户状态更新成功"));

            verify(userService, times(1)).updateStatus(userId, 0);
        }

        @Test
        @DisplayName("异常测试 - 禁用管理员")
        @WithMockUser(authorities = "user:update")
        void updateStatus_DisableAdmin_ReturnsError() throws Exception {
            // Given
            Long userId = 1L;
            Map<String, Object> request = new HashMap<>();
            request.put("status", 0);

            doThrow(new BusinessException("不能禁用管理员账户")).when(userService).updateStatus(userId, 0);

            // When & Then
            mockMvc.perform(put("/api/users/{id}/status", userId)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.code").value(500))
                    .andExpect(jsonPath("$.message").value("不能禁用管理员账户"));

            verify(userService, times(1)).updateStatus(userId, 0);
        }
    }
}
