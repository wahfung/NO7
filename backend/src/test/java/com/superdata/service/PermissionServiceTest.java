package com.superdata.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.superdata.common.PageResult;
import com.superdata.dto.PageQuery;
import com.superdata.dto.PermissionDTO;
import com.superdata.entity.Permission;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.PermissionMapper;
import com.superdata.service.impl.PermissionServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * PermissionService 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("PermissionService 单元测试")
class PermissionServiceTest {

    @Mock
    private PermissionMapper permissionMapper;

    @InjectMocks
    private PermissionServiceImpl permissionService;

    /**
     * 创建测试权限
     */
    private Permission createTestPermission(Long id, String code, String name) {
        Permission permission = new Permission();
        permission.setId(id);
        permission.setPermissionCode(code);
        permission.setPermissionName(name);
        permission.setApiPath("/api/" + code.replace(":", "/"));
        permission.setMethod("GET");
        permission.setDescription(name + "权限");
        permission.setStatus(1);
        permission.setCreatedAt(LocalDateTime.now());
        permission.setUpdatedAt(LocalDateTime.now());
        return permission;
    }

    /**
     * 创建测试PermissionDTO
     */
    private PermissionDTO createTestPermissionDTO(String code, String name) {
        PermissionDTO dto = new PermissionDTO();
        dto.setPermissionCode(code);
        dto.setPermissionName(name);
        dto.setApiPath("/api/test");
        dto.setMethod("POST");
        dto.setDescription("测试权限");
        dto.setStatus(1);
        return dto;
    }

    @Nested
    @DisplayName("分页查询权限测试")
    class GetPageTests {

        @Test
        @DisplayName("正常查询 - 无筛选条件")
        void getPage_WithoutFilters_ReturnsPageResult() {
            // Given
            PageQuery query = new PageQuery();
            Page<Permission> page = new Page<>(1, 10);
            page.setRecords(Arrays.asList(
                    createTestPermission(1L, "user:list", "用户列表"),
                    createTestPermission(2L, "user:create", "创建用户")
            ));
            page.setTotal(2);

            when(permissionMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            // When
            PageResult<Permission> result = permissionService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(2);
            assertThat(result.getTotal()).isEqualTo(2);
            assertThat(result.getCurrent()).isEqualTo(1);
            assertThat(result.getSize()).isEqualTo(10);

            verify(permissionMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("正常查询 - 有关键字筛选")
        void getPage_WithKeyword_ReturnsFilteredResult() {
            // Given
            PageQuery query = new PageQuery();
            query.setKeyword("user");

            Page<Permission> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(createTestPermission(1L, "user:list", "用户列表")));
            page.setTotal(1);

            when(permissionMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            // When
            PageResult<Permission> result = permissionService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
            assertThat(result.getTotal()).isEqualTo(1);
            assertThat(result.getRecords().get(0).getPermissionCode()).contains("user");
            verify(permissionMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("正常查询 - 有状态筛选")
        void getPage_WithStatus_ReturnsFilteredResult() {
            // Given
            PageQuery query = new PageQuery();
            query.setStatus(1);

            Page<Permission> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(createTestPermission(1L, "active:perm", "启用权限")));
            page.setTotal(1);

            when(permissionMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            // When
            PageResult<Permission> result = permissionService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
            assertThat(result.getTotal()).isEqualTo(1);
            verify(permissionMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("边缘情况 - 无数据时返回空列表")
        void getPage_EmptyData_ReturnsEmptyResult() {
            // Given
            PageQuery query = new PageQuery();
            Page<Permission> page = new Page<>(1, 10);
            page.setRecords(Collections.emptyList());
            page.setTotal(0);

            when(permissionMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            // When
            PageResult<Permission> result = permissionService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).isEmpty();
            assertThat(result.getTotal()).isEqualTo(0);
            verify(permissionMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        }
    }

    @Nested
    @DisplayName("获取所有权限测试")
    class GetAllPermissionsTests {

        @Test
        @DisplayName("正常查询 - 返回所有启用权限")
        void getAllPermissions_HasData_ReturnsPermissionList() {
            // Given
            List<Permission> expectedPermissions = Arrays.asList(
                    createTestPermission(1L, "user:list", "用户列表"),
                    createTestPermission(2L, "user:create", "创建用户"),
                    createTestPermission(3L, "role:list", "角色列表")
            );
            when(permissionMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(expectedPermissions);

            // When
            List<Permission> result = permissionService.getAllPermissions();

            // Then
            assertThat(result).isNotNull();
            assertThat(result).hasSize(3);
            assertThat(result).extracting(Permission::getPermissionCode)
                    .containsExactly("user:list", "user:create", "role:list");
            verify(permissionMapper, times(1)).selectList(any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("边缘情况 - 无启用权限时返回空列表")
        void getAllPermissions_EmptyData_ReturnsEmptyList() {
            // Given
            when(permissionMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

            // When
            List<Permission> result = permissionService.getAllPermissions();

            // Then
            assertThat(result).isNotNull();
            assertThat(result).isEmpty();
            verify(permissionMapper, times(1)).selectList(any(LambdaQueryWrapper.class));
        }
    }

    @Nested
    @DisplayName("创建权限测试")
    class CreatePermissionTests {

        @Test
        @DisplayName("正常创建 - 权限编码不存在")
        void createPermission_NewPermission_Success() {
            // Given
            PermissionDTO dto = createTestPermissionDTO("test:create", "创建测试");
            when(permissionMapper.selectByPermissionCode(dto.getPermissionCode())).thenReturn(null);
            when(permissionMapper.insert(any(Permission.class))).thenAnswer(invocation -> {
                Permission permission = invocation.getArgument(0);
                permission.setId(1L);
                return 1;
            });

            // When
            Permission result = permissionService.createPermission(dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getPermissionCode()).isEqualTo("test:create");
            assertThat(result.getPermissionName()).isEqualTo("创建测试");
            assertThat(result.getStatus()).isEqualTo(1);

            verify(permissionMapper, times(1)).selectByPermissionCode(dto.getPermissionCode());
            verify(permissionMapper, times(1)).insert(any(Permission.class));
        }

        @Test
        @DisplayName("异常测试 - 权限编码已存在")
        void createPermission_PermissionCodeExists_ThrowsBusinessException() {
            // Given
            PermissionDTO dto = createTestPermissionDTO("existing:code", "已存在");
            when(permissionMapper.selectByPermissionCode(dto.getPermissionCode()))
                    .thenReturn(createTestPermission(1L, "existing:code", "已存在"));

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> permissionService.createPermission(dto));
            assertThat(exception.getMessage()).isEqualTo("权限编码已存在");

            verify(permissionMapper, times(1)).selectByPermissionCode(dto.getPermissionCode());
            verify(permissionMapper, never()).insert(any(Permission.class));
        }

        @Test
        @DisplayName("正常创建 - 不指定状态时默认启用")
        void createPermission_WithoutStatus_DefaultEnabled() {
            // Given
            PermissionDTO dto = createTestPermissionDTO("test:default", "默认状态");
            dto.setStatus(null);

            when(permissionMapper.selectByPermissionCode(dto.getPermissionCode())).thenReturn(null);
            when(permissionMapper.insert(any(Permission.class))).thenAnswer(invocation -> {
                Permission permission = invocation.getArgument(0);
                permission.setId(1L);
                return 1;
            });

            // When
            Permission result = permissionService.createPermission(dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getStatus()).isEqualTo(1);

            verify(permissionMapper, times(1)).insert(any(Permission.class));
        }
    }

    @Nested
    @DisplayName("更新权限测试")
    class UpdatePermissionTests {

        @Test
        @DisplayName("正常更新 - 权限存在且编码不变")
        void updatePermission_PermissionExistsSameCode_Success() {
            // Given
            Long permissionId = 1L;
            Permission existingPermission = createTestPermission(permissionId, "original:code", "原始名称");
            PermissionDTO dto = createTestPermissionDTO("original:code", "更新后名称");

            when(permissionMapper.selectById(permissionId)).thenReturn(existingPermission);
            when(permissionMapper.updateById(any(Permission.class))).thenReturn(1);

            // When
            Permission result = permissionService.updatePermission(permissionId, dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getPermissionName()).isEqualTo("更新后名称");
            assertThat(result.getPermissionCode()).isEqualTo("original:code");

            verify(permissionMapper, times(1)).selectById(permissionId);
            verify(permissionMapper, never()).selectByPermissionCode(anyString());
            verify(permissionMapper, times(1)).updateById(any(Permission.class));
        }

        @Test
        @DisplayName("正常更新 - 修改编码且新编码可用")
        void updatePermission_ChangeCodeAvailable_Success() {
            // Given
            Long permissionId = 1L;
            Permission existingPermission = createTestPermission(permissionId, "original:code", "原始名称");
            PermissionDTO dto = createTestPermissionDTO("new:code", "新名称");

            when(permissionMapper.selectById(permissionId)).thenReturn(existingPermission);
            when(permissionMapper.selectByPermissionCode("new:code")).thenReturn(null);
            when(permissionMapper.updateById(any(Permission.class))).thenReturn(1);

            // When
            Permission result = permissionService.updatePermission(permissionId, dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getPermissionCode()).isEqualTo("new:code");
            assertThat(result.getPermissionName()).isEqualTo("新名称");

            verify(permissionMapper, times(1)).selectById(permissionId);
            verify(permissionMapper, times(1)).selectByPermissionCode("new:code");
            verify(permissionMapper, times(1)).updateById(any(Permission.class));
        }

        @Test
        @DisplayName("异常测试 - 权限不存在")
        void updatePermission_PermissionNotExists_ThrowsBusinessException() {
            // Given
            Long permissionId = 999L;
            PermissionDTO dto = createTestPermissionDTO("test:code", "测试");
            when(permissionMapper.selectById(permissionId)).thenReturn(null);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> permissionService.updatePermission(permissionId, dto));
            assertThat(exception.getMessage()).isEqualTo("权限不存在");

            verify(permissionMapper, times(1)).selectById(permissionId);
            verify(permissionMapper, never()).updateById(any(Permission.class));
        }

        @Test
        @DisplayName("异常测试 - 新编码已存在")
        void updatePermission_NewCodeExists_ThrowsBusinessException() {
            // Given
            Long permissionId = 1L;
            Permission existingPermission = createTestPermission(permissionId, "original:code", "原始名称");
            PermissionDTO dto = createTestPermissionDTO("existing:code", "新名称");

            when(permissionMapper.selectById(permissionId)).thenReturn(existingPermission);
            when(permissionMapper.selectByPermissionCode("existing:code"))
                    .thenReturn(createTestPermission(2L, "existing:code", "已存在"));

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> permissionService.updatePermission(permissionId, dto));
            assertThat(exception.getMessage()).isEqualTo("权限编码已存在");

            verify(permissionMapper, times(1)).selectById(permissionId);
            verify(permissionMapper, times(1)).selectByPermissionCode("existing:code");
            verify(permissionMapper, never()).updateById(any(Permission.class));
        }
    }

    @Nested
    @DisplayName("删除权限测试")
    class DeletePermissionTests {

        @Test
        @DisplayName("正常删除 - 权限存在")
        void deletePermission_PermissionExists_Success() {
            // Given
            Long permissionId = 1L;
            Permission permission = createTestPermission(permissionId, "test:delete", "待删除");
            when(permissionMapper.selectById(permissionId)).thenReturn(permission);

            // When
            permissionService.deletePermission(permissionId);

            // Then
            verify(permissionMapper, times(1)).selectById(permissionId);
            verify(permissionMapper, times(1)).deleteById(permissionId);
        }

        @Test
        @DisplayName("异常测试 - 权限不存在")
        void deletePermission_PermissionNotExists_ThrowsBusinessException() {
            // Given
            Long permissionId = 999L;
            when(permissionMapper.selectById(permissionId)).thenReturn(null);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> permissionService.deletePermission(permissionId));
            assertThat(exception.getMessage()).isEqualTo("权限不存在");

            verify(permissionMapper, times(1)).selectById(permissionId);
            verify(permissionMapper, never()).deleteById(anyLong());
        }
    }
}
