package com.superdata.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.superdata.common.PageResult;
import com.superdata.common.Result;
import com.superdata.dto.PageQuery;
import com.superdata.dto.PermissionDTO;
import com.superdata.entity.Permission;
import com.superdata.service.PermissionService;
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
import java.util.Collections;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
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

    private Permission testPermission;
    private PermissionDTO testPermissionDTO;
    private PageResult<Permission> testPageResult;

    @BeforeEach
    void setUp() {
        testPermission = new Permission();
        testPermission.setId(1L);
        testPermission.setPermissionName("测试权限");
        testPermission.setPermissionCode("test:permission");
        testPermission.setApiPath("/api/test");
        testPermission.setMethod("GET");
        testPermission.setDescription("这是一个测试权限");
        testPermission.setStatus(1);
        testPermission.setCreatedAt(LocalDateTime.now());
        testPermission.setUpdatedAt(LocalDateTime.now());

        testPermissionDTO = new PermissionDTO();
        testPermissionDTO.setPermissionName("测试权限");
        testPermissionDTO.setPermissionCode("test:permission");
        testPermissionDTO.setApiPath("/api/test");
        testPermissionDTO.setMethod("GET");
        testPermissionDTO.setDescription("这是一个测试权限");
        testPermissionDTO.setStatus(1);

        testPageResult = new PageResult<>();
        testPageResult.setRecords(Collections.singletonList(testPermission));
        testPageResult.setTotal(1L);
        testPageResult.setCurrent(1L);
        testPageResult.setPages(1L);
        testPageResult.setSize(10L);
    }

    @Nested
    @DisplayName("获取权限分页列表测试")
    class ListTests {

        @Test
        @WithMockUser(authorities = "permission:list")
        @DisplayName("正常获取权限列表")
        void list_ShouldReturnPageResult() throws Exception {
            when(permissionService.getPage(any(PageQuery.class))).thenReturn(testPageResult);

            mockMvc.perform(get("/api/permissions")
                            .param("page", "1")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.records").isArray())
                    .andExpect(jsonPath("$.data.total").value(1));

            verify(permissionService).getPage(any(PageQuery.class));
        }

        @Test
        @WithMockUser(authorities = "permission:list")
        @DisplayName("获取权限列表 - 带关键字搜索")
        void list_WithKeyword_ShouldReturnFilteredResults() throws Exception {
            when(permissionService.getPage(any(PageQuery.class))).thenReturn(testPageResult);

            mockMvc.perform(get("/api/permissions")
                            .param("page", "1")
                            .param("size", "10")
                            .param("keyword", "测试"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));

            verify(permissionService).getPage(any(PageQuery.class));
        }

        @Test
        @WithMockUser(authorities = "permission:list")
        @DisplayName("获取权限列表 - 空结果")
        void list_WithNoResults_ShouldReturnEmptyPage() throws Exception {
            PageResult<Permission> emptyResult = new PageResult<>();
            emptyResult.setRecords(Collections.emptyList());
            emptyResult.setTotal(0L);
            when(permissionService.getPage(any(PageQuery.class))).thenReturn(emptyResult);

            mockMvc.perform(get("/api/permissions")
                            .param("page", "1")
                            .param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.records").isArray())
                    .andExpect(jsonPath("$.data.total").value(0));
        }
    }

    @Nested
    @DisplayName("获取所有权限测试")
    class ListAllTests {

        @Test
        @WithMockUser(authorities = "permission:list")
        @DisplayName("正常获取所有权限")
        void listAll_ShouldReturnAllActivePermissions() throws Exception {
            when(permissionService.getAllPermissions()).thenReturn(Collections.singletonList(testPermission));

            mockMvc.perform(get("/api/permissions/all"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data[0].permissionCode").value("test:permission"));

            verify(permissionService).getAllPermissions();
        }

        @Test
        @WithMockUser(authorities = "permission:list")
        @DisplayName("获取所有权限 - 无启用权限")
        void listAll_WithNoActivePermissions_ShouldReturnEmptyList() throws Exception {
            when(permissionService.getAllPermissions()).thenReturn(Collections.emptyList());

            mockMvc.perform(get("/api/permissions/all"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray());
        }
    }

    @Nested
    @DisplayName("获取权限详情测试")
    class GetTests {

        @Test
        @WithMockUser(authorities = "permission:list")
        @DisplayName("正常获取权限详情")
        void get_ShouldReturnPermission() throws Exception {
            when(permissionService.getById(1L)).thenReturn(testPermission);

            mockMvc.perform(get("/api/permissions/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.permissionCode").value("test:permission"));

            verify(permissionService).getById(1L);
        }

        @Test
        @WithMockUser(authorities = "permission:list")
        @DisplayName("获取权限详情 - 权限不存在")
        void get_WhenPermissionNotExists_ShouldReturnNull() throws Exception {
            when(permissionService.getById(999L)).thenReturn(null);

            mockMvc.perform(get("/api/permissions/999"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").doesNotExist());
        }
    }

    @Nested
    @DisplayName("创建权限测试")
    class CreateTests {

        @Test
        @WithMockUser(authorities = "permission:create")
        @DisplayName("正常创建权限")
        void create_ShouldCreatePermission() throws Exception {
            when(permissionService.createPermission(any(PermissionDTO.class))).thenReturn(testPermission);

            mockMvc.perform(post("/api/permissions")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testPermissionDTO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("权限创建成功"))
                    .andExpect(jsonPath("$.data.permissionCode").value("test:permission"));

            verify(permissionService).createPermission(any(PermissionDTO.class));
        }

        @Test
        @WithMockUser(authorities = "permission:create")
        @DisplayName("创建权限 - 权限名为空")
        void create_WithBlankPermissionName_ShouldReturn400() throws Exception {
            testPermissionDTO.setPermissionName("");

            mockMvc.perform(post("/api/permissions")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testPermissionDTO)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("更新权限测试")
    class UpdateTests {

        @Test
        @WithMockUser(authorities = "permission:update")
        @DisplayName("正常更新权限")
        void update_ShouldUpdatePermission() throws Exception {
            when(permissionService.updatePermission(eq(1L), any(PermissionDTO.class))).thenReturn(testPermission);

            mockMvc.perform(put("/api/permissions/1")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(testPermissionDTO)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("权限更新成功"))
                    .andExpect(jsonPath("$.data.permissionCode").value("test:permission"));

            verify(permissionService).updatePermission(eq(1L), any(PermissionDTO.class));
        }
    }

    @Nested
    @DisplayName("删除权限测试")
    class DeleteTests {

        @Test
        @WithMockUser(authorities = "permission:delete")
        @DisplayName("正常删除权限")
        void delete_ShouldDeletePermission() throws Exception {
            doNothing().when(permissionService).deletePermission(1L);

            mockMvc.perform(delete("/api/permissions/1")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("权限删除成功"));

            verify(permissionService).deletePermission(1L);
        }
    }
}
