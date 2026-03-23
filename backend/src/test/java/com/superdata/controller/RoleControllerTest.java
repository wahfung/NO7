package com.superdata.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.superdata.common.PageResult;
import com.superdata.dto.PageQuery;
import com.superdata.dto.RoleDTO;
import com.superdata.entity.Permission;
import com.superdata.entity.Role;
import com.superdata.mapper.RolePermissionMapper;
import com.superdata.service.RoleService;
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

    private Role role;
    private RoleDTO roleDTO;

    @BeforeEach
    void setUp() {
        role = new Role();
        role.setId(1L);
        role.setRoleName("普通用户");
        role.setRoleCode("USER");
        role.setDescription("普通用户角色");
        role.setStatus(1);

        roleDTO = new RoleDTO();
        roleDTO.setRoleName("普通用户");
        roleDTO.setRoleCode("USER");
        roleDTO.setDescription("普通用户角色");
        roleDTO.setStatus(1);
    }

    @Test
    @DisplayName("获取角色分页列表 - 正常流程")
    @WithMockUser(authorities = "role:list")
    void list_WithValidQuery_ShouldReturnPageResult() throws Exception {
        // Given
        PageResult<Role> pageResult = new PageResult<>();
        pageResult.setRecords(Arrays.asList(role));
        pageResult.setTotal(1L);
        pageResult.setCurrent(1L);
        pageResult.setPages(1L);
        pageResult.setSize(10L);

        when(roleService.getPage(any(PageQuery.class))).thenReturn(pageResult);

        // When & Then
        mockMvc.perform(get("/api/roles")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].roleCode").value("USER"));
    }

    @Test
    @DisplayName("获取角色分页列表 - 无权限")
    @WithMockUser(authorities = "other:permission")
    void list_WithoutPermission_ShouldReturnForbidden() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/roles"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("获取所有角色 - 正常流程")
    @WithMockUser(authorities = "role:list")
    void listAll_ShouldReturnAllRoles() throws Exception {
        // Given
        Role role2 = new Role();
        role2.setId(2L);
        role2.setRoleCode("ADMIN");

        when(roleService.getAllRoles()).thenReturn(Arrays.asList(role, role2));

        // When & Then
        mockMvc.perform(get("/api/roles/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    @DisplayName("获取角色详情 - 正常流程")
    @WithMockUser(authorities = "role:list")
    void get_WithValidId_ShouldReturnRole() throws Exception {
        // Given
        Permission permission = new Permission();
        permission.setId(1L);
        permission.setPermissionCode("user:list");
        role.setPermissions(Arrays.asList(permission));

        when(roleService.getRoleWithPermissions(1L)).thenReturn(role);

        // When & Then
        mockMvc.perform(get("/api/roles/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.roleCode").value("USER"))
                .andExpect(jsonPath("$.data.permissions[0].permissionCode").value("user:list"));
    }

    @Test
    @DisplayName("获取角色权限ID列表 - 正常流程")
    @WithMockUser(authorities = "role:list")
    void getRolePermissions_WithValidId_ShouldReturnPermissionIds() throws Exception {
        // Given
        when(rolePermissionMapper.selectPermissionIdsByRoleId(1L)).thenReturn(Arrays.asList(1L, 2L, 3L));

        // When & Then
        mockMvc.perform(get("/api/roles/1/permissions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(3));
    }

    @Test
    @DisplayName("创建角色 - 正常流程")
    @WithMockUser(authorities = "role:create")
    void create_WithValidData_ShouldReturnCreatedRole() throws Exception {
        // Given
        when(roleService.createRole(any(RoleDTO.class))).thenReturn(role);

        // When & Then
        mockMvc.perform(post("/api/roles")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roleDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("角色创建成功"))
                .andExpect(jsonPath("$.data.roleCode").value("USER"));
    }

    @Test
    @DisplayName("创建角色 - 角色名称为空")
    @WithMockUser(authorities = "role:create")
    void create_WithEmptyRoleName_ShouldReturnBadRequest() throws Exception {
        // Given
        roleDTO.setRoleName("");

        // When & Then
        mockMvc.perform(post("/api/roles")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roleDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("创建角色 - 角色编码为空")
    @WithMockUser(authorities = "role:create")
    void create_WithEmptyRoleCode_ShouldReturnBadRequest() throws Exception {
        // Given
        roleDTO.setRoleCode("");

        // When & Then
        mockMvc.perform(post("/api/roles")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roleDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("更新角色 - 正常流程")
    @WithMockUser(authorities = "role:update")
    void update_WithValidData_ShouldReturnUpdatedRole() throws Exception {
        // Given
        role.setRoleName("更新后的角色名");
        when(roleService.updateRole(eq(1L), any(RoleDTO.class))).thenReturn(role);

        roleDTO.setRoleName("更新后的角色名");

        // When & Then
        mockMvc.perform(put("/api/roles/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roleDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("角色更新成功"))
                .andExpect(jsonPath("$.data.roleName").value("更新后的角色名"));
    }

    @Test
    @DisplayName("删除角色 - 正常流程")
    @WithMockUser(authorities = "role:delete")
    void delete_WithValidId_ShouldReturnSuccess() throws Exception {
        // Given
        doNothing().when(roleService).deleteRole(1L);

        // When & Then
        mockMvc.perform(delete("/api/roles/1")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("角色删除成功"));
    }

    @Test
    @DisplayName("更新角色权限 - 正常流程")
    @WithMockUser(authorities = "role:update")
    void updatePermissions_WithValidData_ShouldReturnSuccess() throws Exception {
        // Given
        doNothing().when(roleService).updateRolePermissions(eq(1L), anyList());

        Map<String, Object> request = new HashMap<>();
        request.put("permissionIds", Arrays.asList(1L, 2L, 3L));

        // When & Then
        mockMvc.perform(put("/api/roles/1/permissions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("角色权限更新成功"));
    }

    @Test
    @DisplayName("更新角色权限 - 空权限列表")
    @WithMockUser(authorities = "role:update")
    void updatePermissions_WithEmptyPermissions_ShouldReturnSuccess() throws Exception {
        // Given
        doNothing().when(roleService).updateRolePermissions(eq(1L), anyList());

        Map<String, Object> request = new HashMap<>();
        request.put("permissionIds", Collections.emptyList());

        // When & Then
        mockMvc.perform(put("/api/roles/1/permissions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("角色权限更新成功"));
    }
}
