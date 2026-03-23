package com.superdata.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.superdata.common.PageResult;
import com.superdata.common.Result;
import com.superdata.dto.PageQuery;
import com.superdata.dto.RoleDTO;
import com.superdata.entity.Permission;
import com.superdata.entity.Role;
import com.superdata.mapper.RolePermissionMapper;
import com.superdata.service.RoleService;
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

@WebMvcTest(RoleController.class)
@DisplayName("角色控制器测试")
class RoleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RoleService roleService;

    @MockBean
    private RolePermissionMapper rolePermissionMapper;

    private Role testRole;
    private RoleDTO testRoleDTO;
    private PageResult<Role> testPageResult;

    @BeforeEach
    void setUp() {
        testRole = new Role();
        testRole.setId(1L);
        testRole.setRoleName("测试角色");
        testRole.setRoleCode("TEST_ROLE");
        testRole.setDescription("这是一个测试角色");
        testRole.setStatus(1);
        testRole.setCreatedAt(LocalDateTime.now());
        testRole.setUpdatedAt(LocalDateTime.now());

        testRoleDTO = new RoleDTO();
        testRoleDTO.setRoleName("测试角色");
        testRoleDTO.setRoleCode("TEST_ROLE");
        testRoleDTO.setDescription("这是一个测试角色");
        testRoleDTO.setStatus(1);

        testPageResult = new PageResult<>();
        testPageResult.setRecords(Collections.singletonList(testRole));
        testPageResult.setTotal(1L);
        testPageResult.setCurrent(1L);
        testPageResult.setPages(1L);
        testPageResult.setSize(10L);
    }

    @Nested
    @DisplayName("获取角色分页列表测试")
    class ListTests {

        @Test
        @WithMockUser(authorities = "role:list")
        @DisplayName("正常获取角色列表")
        void list_ShouldReturnPageResult() throws Exception {
            when(roleService.getPage(any(PageQuery.class))).thenReturn(testPageResult);

            mockMvc.perform(get("/api/roles")
                            .param("page", "1")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.records").isArray())
                    .andExpect(jsonPath("$.data.total").value(1));

            verify(roleService).getPage(any(PageQuery.class));
        }

        @Test
        @WithMockUser(authorities = "role:list")
        @DisplayName("获取角色列表 - 带关键字搜索")
        void list_WithKeyword_ShouldReturnFilteredResults() throws Exception {
            when(roleService.getPage(any(PageQuery.class))).thenReturn(testPageResult);

            mockMvc.perform(get("/api/roles")
                            .param("page", "1")
                            .param("size", "10")
                            .param("keyword", "测试"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));

            verify(roleService).getPage(any(PageQuery.class));
        }

        @Test
        @WithMockUser(authorities = "role:list")
        @DisplayName("获取角色列表 - 空结果")
        void list_WithNoResults_ShouldReturnEmptyPage() throws Exception {
            PageResult<Role> emptyResult = new PageResult<>();
            emptyResult.setRecords(Collections.emptyList());
            emptyResult.setTotal(0L);
            when(roleService.getPage(any(PageQuery.class))).thenReturn(emptyResult);

            mockMvc.perform(get("/api/roles")
                            .param("page", "1")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.records").isArray())
                    .andExpect(jsonPath("$.data.total").value(0));
        }
    }

    @Nested
    @DisplayName("获取所有角色测试")
    class ListAllTests {

        @Test
        @WithMockUser(authorities = "role:list")
        @DisplayName("正常获取所有角色")
        void listAll_ShouldReturnAllActiveRoles() throws Exception {
            when(roleService.getAllRoles()).thenReturn(Collections.singletonList(testRole));

            mockMvc.perform(get("/api/roles/all"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data[0].roleCode").value("TEST_ROLE"));

            verify(roleService).getAllRoles();
        }

        @Test
        @WithMockUser(authorities = "role:list")
        @DisplayName("获取所有角色 - 无启用角色")
        void listAll_WithNoActiveRoles_ShouldReturnEmptyList() throws Exception {
            when(roleService.getAllRoles()).thenReturn(Collections.emptyList());

            mockMvc.perform(get("/api/roles/all"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray());
        }
    }

    @Nested
    @DisplayName("获取角色详情测试")
    class GetTests {

        @Test
        @WithMockUser(authorities = "role:list")
        @DisplayName("正常获取角色详情")
        void get_ShouldReturnRole() throws Exception {
            Permission permission = new Permission();
            permission.setId(1L);
            permission.setPermissionName("测试权限");
            testRole.setPermissions(Collections.singletonList(permission));

            when(roleService.getRoleWithPermissions(1L)).thenReturn(testRole);

            mockMvc.perform(get("/api/roles/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.roleCode").value("TEST_ROLE"));

            verify(roleService).getRoleWithPermissions(1L);
        }

        @Test
        @WithMockUser(authorities = "role:list")
        @DisplayName("获取角色详情 - 角色不存在")
        void get_WhenRoleNotExists_ShouldReturnNull() throws Exception {
            when(roleService.getRoleWithPermissions(999L)).thenReturn(null);

            mockMvc.perform(get("/api/roles/999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").doesNotExist());
        }
    }

    @Nested
    @DisplayName("获取角色权限ID列表测试")
    class GetRolePermissionsTests {

        @Test
        @WithMockUser(authorities = "role:list")
        @DisplayName("正常获取角色权限ID列表")
        void getRolePermissions_ShouldReturnPermissionIds() throws Exception {
            when(rolePermissionMapper.selectPermissionIdsByRoleId(1L)).thenReturn(Arrays.asList(1L, 2L));

            mockMvc.perform(get("/api/roles/1/permissions"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data[0]").value(1));

            verify(rolePermissionMapper).selectPermissionIdsByRoleId(1L);
        }
    }

    @Nested
    @DisplayName("创建角色测试")
    class CreateTests {

        @Test
        @WithMockUser(authorities = "role:create")
        @DisplayName("正常创建角色")
        void create_ShouldCreateRole() throws Exception {
            when(roleService.createRole(any(RoleDTO.class))).thenReturn(testRole);

            mockMvc.perform(post("/api/roles")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testRoleDTO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("角色创建成功"))
                    .andExpect(jsonPath("$.data.roleCode").value("TEST_ROLE"));

            verify(roleService).createRole(any(RoleDTO.class));
        }

        @Test
        @WithMockUser(authorities = "role:create")
        @DisplayName("创建角色 - 角色名为空")
        void create_WithBlankRoleName_ShouldReturn400() throws Exception {
            testRoleDTO.setRoleName("");

            mockMvc.perform(post("/api/roles")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testRoleDTO)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("更新角色测试")
    class UpdateTests {

        @Test
        @WithMockUser(authorities = "role:update")
        @DisplayName("正常更新角色")
        void update_ShouldUpdateRole() throws Exception {
            when(roleService.updateRole(eq(1L), any(RoleDTO.class))).thenReturn(testRole);

            mockMvc.perform(put("/api/roles/1")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testRoleDTO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("角色更新成功"))
                    .andExpect(jsonPath("$.data.roleCode").value("TEST_ROLE"));

            verify(roleService).updateRole(eq(1L), any(RoleDTO.class));
        }
    }

    @Nested
    @DisplayName("删除角色测试")
    class DeleteTests {

        @Test
        @WithMockUser(authorities = "role:delete")
        @DisplayName("正常删除角色")
        void delete_ShouldDeleteRole() throws Exception {
            doNothing().when(roleService).deleteRole(1L);

            mockMvc.perform(delete("/api/roles/1")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("角色删除成功"));

            verify(roleService).deleteRole(1L);
        }
    }

    @Nested
    @DisplayName("更新角色权限测试")
    class UpdatePermissionsTests {

        @Test
        @WithMockUser(authorities = "role:update")
        @DisplayName("正常更新角色权限")
        void updatePermissions_ShouldUpdatePermissions() throws Exception {
            doNothing().when(roleService).updateRolePermissions(eq(1L), anyList());

            mockMvc.perform(put("/api/roles/1/permissions")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"permissionIds\": [1, 2]}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("角色权限更新成功"));

            verify(roleService).updateRolePermissions(eq(1L), anyList());
        }

        @Test
        @WithMockUser(authorities = "role:update")
        @DisplayName("更新角色权限 - 清空权限")
        void updatePermissions_WithEmptyPermissionIds_ShouldClearPermissions() throws Exception {
            doNothing().when(roleService).updateRolePermissions(eq(1L), any());

            mockMvc.perform(put("/api/roles/1/permissions")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"permissionIds\": []}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));
        }
    }
}
