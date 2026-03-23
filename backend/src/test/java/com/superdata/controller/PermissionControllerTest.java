package com.superdata.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.superdata.common.PageResult;
import com.superdata.dto.PageQuery;
import com.superdata.dto.PermissionDTO;
import com.superdata.entity.Permission;
import com.superdata.service.PermissionService;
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

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PermissionController.class)
@DisplayName("权限控制器测试")
class PermissionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PermissionService permissionService;

    private Permission permission;
    private PermissionDTO permissionDTO;

    @BeforeEach
    void setUp() {
        permission = new Permission();
        permission.setId(1L);
        permission.setPermissionName("用户列表");
        permission.setPermissionCode("user:list");
        permission.setApiPath("/api/users");
        permission.setMethod("GET");
        permission.setDescription("查看用户列表");
        permission.setStatus(1);

        permissionDTO = new PermissionDTO();
        permissionDTO.setPermissionName("用户列表");
        permissionDTO.setPermissionCode("user:list");
        permissionDTO.setApiPath("/api/users");
        permissionDTO.setMethod("GET");
        permissionDTO.setDescription("查看用户列表");
        permissionDTO.setStatus(1);
    }

    @Test
    @DisplayName("获取权限分页列表 - 正常流程")
    @WithMockUser(authorities = "permission:list")
    void list_WithValidQuery_ShouldReturnPageResult() throws Exception {
        // Given
        PageResult<Permission> pageResult = new PageResult<>();
        pageResult.setRecords(Arrays.asList(permission));
        pageResult.setTotal(1L);
        pageResult.setCurrent(1L);
        pageResult.setPages(1L);
        pageResult.setSize(10L);

        when(permissionService.getPage(any(PageQuery.class))).thenReturn(pageResult);

        // When & Then
        mockMvc.perform(get("/api/permissions")
                        .param("page", "1")
                        .param("size", "10")
                        .param("keyword", "user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].permissionCode").value("user:list"));
    }

    @Test
    @DisplayName("获取权限分页列表 - 无权限")
    @WithMockUser(authorities = "other:permission")
    void list_WithoutPermission_ShouldReturnForbidden() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/permissions"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("获取所有权限 - 正常流程")
    @WithMockUser(authorities = "permission:list")
    void listAll_ShouldReturnAllPermissions() throws Exception {
        // Given
        Permission permission2 = new Permission();
        permission2.setId(2L);
        permission2.setPermissionCode("user:create");

        when(permissionService.getAllPermissions()).thenReturn(Arrays.asList(permission, permission2));

        // When & Then
        mockMvc.perform(get("/api/permissions/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    @DisplayName("获取权限详情 - 正常流程")
    @WithMockUser(authorities = "permission:list")
    void get_WithValidId_ShouldReturnPermission() throws Exception {
        // Given
        when(permissionService.getById(1L)).thenReturn(permission);

        // When & Then
        mockMvc.perform(get("/api/permissions/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.permissionCode").value("user:list"))
                .andExpect(jsonPath("$.data.apiPath").value("/api/users"))
                .andExpect(jsonPath("$.data.method").value("GET"));
    }

    @Test
    @DisplayName("获取权限详情 - 权限不存在")
    @WithMockUser(authorities = "permission:list")
    void get_WithNonExistentId_ShouldReturnNull() throws Exception {
        // Given
        when(permissionService.getById(999L)).thenReturn(null);

        // When & Then
        mockMvc.perform(get("/api/permissions/999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    @DisplayName("创建权限 - 正常流程")
    @WithMockUser(authorities = "permission:create")
    void create_WithValidData_ShouldReturnCreatedPermission() throws Exception {
        // Given
        when(permissionService.createPermission(any(PermissionDTO.class))).thenReturn(permission);

        // When & Then
        mockMvc.perform(post("/api/permissions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(permissionDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("权限创建成功"))
                .andExpect(jsonPath("$.data.permissionCode").value("user:list"))
                .andExpect(jsonPath("$.data.apiPath").value("/api/users"));
    }

    @Test
    @DisplayName("创建权限 - 权限名称为空")
    @WithMockUser(authorities = "permission:create")
    void create_WithEmptyPermissionName_ShouldReturnBadRequest() throws Exception {
        // Given
        permissionDTO.setPermissionName("");

        // When & Then
        mockMvc.perform(post("/api/permissions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(permissionDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("创建权限 - 权限编码为空")
    @WithMockUser(authorities = "permission:create")
    void create_WithEmptyPermissionCode_ShouldReturnBadRequest() throws Exception {
        // Given
        permissionDTO.setPermissionCode("");

        // When & Then
        mockMvc.perform(post("/api/permissions")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(permissionDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("更新权限 - 正常流程")
    @WithMockUser(authorities = "permission:update")
    void update_WithValidData_ShouldReturnUpdatedPermission() throws Exception {
        // Given
        permission.setPermissionName("更新后的权限名");
        permission.setDescription("更新后的描述");
        when(permissionService.updatePermission(eq(1L), any(PermissionDTO.class))).thenReturn(permission);

        permissionDTO.setPermissionName("更新后的权限名");
        permissionDTO.setDescription("更新后的描述");

        // When & Then
        mockMvc.perform(put("/api/permissions/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(permissionDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("权限更新成功"))
                .andExpect(jsonPath("$.data.permissionName").value("更新后的权限名"))
                .andExpect(jsonPath("$.data.description").value("更新后的描述"));
    }

    @Test
    @DisplayName("删除权限 - 正常流程")
    @WithMockUser(authorities = "permission:delete")
    void delete_WithValidId_ShouldReturnSuccess() throws Exception {
        // Given
        doNothing().when(permissionService).deletePermission(1L);

        // When & Then
        mockMvc.perform(delete("/api/permissions/1")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("权限删除成功"));
    }
}
