package com.superdata.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.superdata.common.PageResult;
import com.superdata.common.Result;
import com.superdata.dto.PageQuery;
import com.superdata.dto.UserDTO;
import com.superdata.entity.User;
import com.superdata.mapper.UserRoleMapper;
import com.superdata.service.UserService;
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

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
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

    private User testUser;
    private UserDTO testUserDTO;
    private PageResult<User> testPageResult;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setPassword("encodedPassword");
        testUser.setNickname("测试用户");
        testUser.setEmail("test@example.com");
        testUser.setPhone("13800138000");
        testUser.setStatus(1);
        testUser.setCreatedAt(LocalDateTime.now());
        testUser.setUpdatedAt(LocalDateTime.now());

        testUserDTO = new UserDTO();
        testUserDTO.setUsername("testuser");
        testUserDTO.setPassword("password123");
        testUserDTO.setNickname("测试用户");
        testUserDTO.setEmail("test@example.com");
        testUserDTO.setPhone("13800138000");
        testUserDTO.setStatus(1);

        testPageResult = new PageResult<>();
        testPageResult.setRecords(Collections.singletonList(testUser));
        testPageResult.setTotal(1L);
        testPageResult.setCurrent(1L);
        testPageResult.setPages(1L);
        testPageResult.setSize(10L);
    }

    @Nested
    @DisplayName("获取用户分页列表测试")
    class ListTests {

        @Test
        @WithMockUser(authorities = "user:list")
        @DisplayName("正常获取用户列表")
        void list_ShouldReturnPageResult() throws Exception {
            when(userService.getPage(any(PageQuery.class))).thenReturn(testPageResult);

            mockMvc.perform(get("/api/users")
                            .param("page", "1")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.records").isArray())
                    .andExpect(jsonPath("$.data.total").value(1));

            verify(userService).getPage(any(PageQuery.class));
        }

        @Test
        @WithMockUser(authorities = "user:list")
        @DisplayName("获取用户列表 - 带关键字搜索")
        void list_WithKeyword_ShouldReturnFilteredResults() throws Exception {
            when(userService.getPage(any(PageQuery.class))).thenReturn(testPageResult);

            mockMvc.perform(get("/api/users")
                            .param("page", "1")
                            .param("size", "10")
                            .param("keyword", "test"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));

            verify(userService).getPage(any(PageQuery.class));
        }

        @Test
        @WithMockUser(authorities = "user:list")
        @DisplayName("获取用户列表 - 带状态过滤")
        void list_WithStatus_ShouldReturnFilteredResults() throws Exception {
            when(userService.getPage(any(PageQuery.class))).thenReturn(testPageResult);

            mockMvc.perform(get("/api/users")
                            .param("page", "1")
                            .param("size", "10")
                            .param("status", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));

            verify(userService).getPage(any(PageQuery.class));
        }

        @Test
        @WithMockUser(authorities = "user:list")
        @DisplayName("获取用户列表 - 空结果")
        void list_WithNoResults_ShouldReturnEmptyPage() throws Exception {
            PageResult<User> emptyResult = new PageResult<>();
            emptyResult.setRecords(Collections.emptyList());
            emptyResult.setTotal(0L);
            when(userService.getPage(any(PageQuery.class))).thenReturn(emptyResult);

            mockMvc.perform(get("/api/users")
                            .param("page", "1")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.records").isArray())
                    .andExpect(jsonPath("$.data.total").value(0));
        }

        @Test
        @DisplayName("获取用户列表 - 未授权")
        void list_WithoutAuthorization_ShouldReturn403() throws Exception {
            mockMvc.perform(get("/api/users"))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("获取用户详情测试")
    class GetTests {

        @Test
        @WithMockUser(authorities = "user:list")
        @DisplayName("正常获取用户详情")
        void get_ShouldReturnUser() throws Exception {
            when(userService.getById(1L)).thenReturn(testUser);
            when(userRoleMapper.selectRoleIdsByUserId(1L)).thenReturn(Collections.emptyList());

            mockMvc.perform(get("/api/users/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.username").value("testuser"));

            verify(userService).getById(1L);
        }

        @Test
        @WithMockUser(authorities = "user:list")
        @DisplayName("获取用户详情 - 用户不存在")
        void get_WhenUserNotExists_ShouldReturnNull() throws Exception {
            when(userService.getById(999L)).thenReturn(null);

            mockMvc.perform(get("/api/users/999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").doesNotExist());
        }
    }

    @Nested
    @DisplayName("获取用户角色ID列表测试")
    class GetUserRolesTests {

        @Test
        @WithMockUser(authorities = "user:list")
        @DisplayName("正常获取用户角色ID列表")
        void getUserRoles_ShouldReturnRoleIds() throws Exception {
            when(userRoleMapper.selectRoleIdsByUserId(1L)).thenReturn(Arrays.asList(1L, 2L));

            mockMvc.perform(get("/api/users/1/roles"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data[0]").value(1));

            verify(userRoleMapper).selectRoleIdsByUserId(1L);
        }
    }

    @Nested
    @DisplayName("创建用户测试")
    class CreateTests {

        @Test
        @WithMockUser(authorities = "user:create")
        @DisplayName("正常创建用户")
        void create_ShouldCreateUser() throws Exception {
            testUser.setPassword(null);
            when(userService.createUser(any(UserDTO.class))).thenReturn(testUser);

            mockMvc.perform(post("/api/users")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testUserDTO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("用户创建成功"))
                    .andExpect(jsonPath("$.data.username").value("testuser"));

            verify(userService).createUser(any(UserDTO.class));
        }

        @Test
        @WithMockUser(authorities = "user:create")
        @DisplayName("创建用户 - 用户名空白")
        void create_WithBlankUsername_ShouldReturn400() throws Exception {
            testUserDTO.setUsername("");

            mockMvc.perform(post("/api/users")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testUserDTO)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @WithMockUser(authorities = "user:create")
        @DisplayName("创建用户 - 用户名过短")
        void create_WithShortUsername_ShouldReturn400() throws Exception {
            testUserDTO.setUsername("ab");

            mockMvc.perform(post("/api/users")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testUserDTO)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @WithMockUser(authorities = "user:create")
        @DisplayName("创建用户 - 邮箱格式错误")
        void create_WithInvalidEmail_ShouldReturn400() throws Exception {
            testUserDTO.setEmail("invalid-email");

            mockMvc.perform(post("/api/users")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testUserDTO)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("更新用户测试")
    class UpdateTests {

        @Test
        @WithMockUser(authorities = "user:update")
        @DisplayName("正常更新用户")
        void update_ShouldUpdateUser() throws Exception {
            testUser.setPassword(null);
            when(userService.updateUser(eq(1L), any(UserDTO.class))).thenReturn(testUser);

            mockMvc.perform(put("/api/users/1")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testUserDTO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("用户更新成功"))
                    .andExpect(jsonPath("$.data.username").value("testuser"));

            verify(userService).updateUser(eq(1L), any(UserDTO.class));
        }

        @Test
        @WithMockUser(authorities = "user:update")
        @DisplayName("更新用户 - 用户名空白")
        void update_WithBlankUsername_ShouldReturn400() throws Exception {
            testUserDTO.setUsername("");

            mockMvc.perform(put("/api/users/1")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testUserDTO)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("删除用户测试")
    class DeleteTests {

        @Test
        @WithMockUser(authorities = "user:delete")
        @DisplayName("正常删除用户")
        void delete_ShouldDeleteUser() throws Exception {
            doNothing().when(userService).deleteUser(1L);

            mockMvc.perform(delete("/api/users/1")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("用户删除成功"));

            verify(userService).deleteUser(1L);
        }
    }

    @Nested
    @DisplayName("更新用户角色测试")
    class UpdateRolesTests {

        @Test
        @WithMockUser(authorities = "user:update")
        @DisplayName("正常更新用户角色")
        void updateRoles_ShouldUpdateRoles() throws Exception {
            doNothing().when(userService).updateUserRoles(eq(1L), anyList());

            mockMvc.perform(put("/api/users/1/roles")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"roleIds\": [1, 2]}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("用户角色更新成功"));

            verify(userService).updateUserRoles(eq(1L), anyList());
        }

        @Test
        @WithMockUser(authorities = "user:update")
        @DisplayName("更新用户角色 - 清空角色")
        void updateRoles_WithEmptyRoleIds_ShouldClearRoles() throws Exception {
            doNothing().when(userService).updateUserRoles(eq(1L), any());

            mockMvc.perform(put("/api/users/1/roles")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"roleIds\": []}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));
        }
    }

    @Nested
    @DisplayName("更新用户状态测试")
    class UpdateStatusTests {

        @Test
        @WithMockUser(authorities = "user:update")
        @DisplayName("正常更新用户状态 - 启用")
        void updateStatus_WhenEnablingUser_ShouldUpdateSuccessfully() throws Exception {
            doNothing().when(userService).updateStatus(1L, 1);

            mockMvc.perform(put("/api/users/1/status")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\": 1}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("用户状态更新成功"));

            verify(userService).updateStatus(1L, 1);
        }

        @Test
        @WithMockUser(authorities = "user:update")
        @DisplayName("正常更新用户状态 - 禁用")
        void updateStatus_WhenDisablingUser_ShouldUpdateSuccessfully() throws Exception {
            doNothing().when(userService).updateStatus(1L, 0);

            mockMvc.perform(put("/api/users/1/status")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\": 0}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));

            verify(userService).updateStatus(1L, 0);
        }
    }
}
