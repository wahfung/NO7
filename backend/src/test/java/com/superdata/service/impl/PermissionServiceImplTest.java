package com.superdata.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.superdata.common.PageResult;
import com.superdata.dto.PageQuery;
import com.superdata.dto.PermissionDTO;
import com.superdata.entity.Permission;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.PermissionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("权限服务实现层测试")
class PermissionServiceImplTest {

    @Mock
    private PermissionMapper permissionMapper;

    @InjectMocks
    private PermissionServiceImpl permissionService;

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
    @DisplayName("分页查询权限 - 正常流程")
    void getPage_WithKeywordAndStatus_ShouldReturnPageResult() {
        // Given
        PageQuery query = new PageQuery();
        query.setPage(1);
        query.setSize(10);
        query.setKeyword("user");
        query.setStatus(1);

        Page<Permission> page = new Page<>(1, 10);
        page.setRecords(Arrays.asList(permission));
        page.setTotal(1L);

        when(permissionMapper.selectPage(any(Page.class), any())).thenReturn(page);

        // When
        PageResult<Permission> result = permissionService.getPage(query);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().get(0).getPermissionCode()).isEqualTo("user:list");
        verify(permissionMapper).selectPage(any(Page.class), any());
    }

    @Test
    @DisplayName("分页查询权限 - 无查询条件")
    void getPage_WithoutConditions_ShouldReturnPageResult() {
        // Given
        PageQuery query = new PageQuery();
        query.setPage(1);
        query.setSize(10);

        Page<Permission> page = new Page<>(1, 10);
        page.setRecords(Collections.emptyList());
        page.setTotal(0L);

        when(permissionMapper.selectPage(any(Page.class), any())).thenReturn(page);

        // When
        PageResult<Permission> result = permissionService.getPage(query);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTotal()).isEqualTo(0L);
        assertThat(result.getRecords()).isEmpty();
    }

    @Test
    @DisplayName("获取所有启用的权限")
    void getAllPermissions_ShouldReturnActivePermissions() {
        // Given
        Permission permission2 = new Permission();
        permission2.setId(2L);
        permission2.setPermissionCode("user:create");

        when(permissionMapper.selectList(any())).thenReturn(Arrays.asList(permission, permission2));

        // When
        List<Permission> result = permissionService.getAllPermissions();

        // Then
        assertThat(result).hasSize(2);
        verify(permissionMapper).selectList(any());
    }

    @Test
    @DisplayName("创建权限 - 正常流程")
    void createPermission_WithValidData_ShouldCreatePermission() {
        // Given
        when(permissionMapper.selectByPermissionCode("user:list")).thenReturn(null);
        when(permissionMapper.insert(any(Permission.class))).thenAnswer(invocation -> {
            Permission p = invocation.getArgument(0);
            p.setId(1L);
            return 1;
        });

        // When
        Permission result = permissionService.createPermission(permissionDTO);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getPermissionCode()).isEqualTo("user:list");
        assertThat(result.getApiPath()).isEqualTo("/api/users");
        assertThat(result.getMethod()).isEqualTo("GET");
        assertThat(result.getStatus()).isEqualTo(1);
        verify(permissionMapper).insert(any(Permission.class));
    }

    @Test
    @DisplayName("创建权限 - 权限编码已存在")
    void createPermission_PermissionCodeExists_ShouldThrowException() {
        // Given
        when(permissionMapper.selectByPermissionCode("user:list")).thenReturn(permission);

        // When & Then
        assertThatThrownBy(() -> permissionService.createPermission(permissionDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("权限编码已存在");
        verify(permissionMapper, never()).insert(any(Permission.class));
    }

    @Test
    @DisplayName("创建权限 - 状态为空时默认为启用")
    void createPermission_StatusNull_ShouldDefaultToActive() {
        // Given
        permissionDTO.setStatus(null);
        when(permissionMapper.selectByPermissionCode("user:list")).thenReturn(null);
        when(permissionMapper.insert(any(Permission.class))).thenAnswer(invocation -> {
            Permission p = invocation.getArgument(0);
            p.setId(1L);
            return 1;
        });

        // When
        Permission result = permissionService.createPermission(permissionDTO);

        // Then
        assertThat(result.getStatus()).isEqualTo(1);
    }

    @Test
    @DisplayName("更新权限 - 正常流程")
    void updatePermission_WithValidData_ShouldUpdatePermission() {
        // Given
        Permission existingPermission = new Permission();
        existingPermission.setId(1L);
        existingPermission.setPermissionCode("user:list");

        when(permissionMapper.selectById(1L)).thenReturn(existingPermission);
        when(permissionMapper.selectByPermissionCode("user:list")).thenReturn(existingPermission);
        when(permissionMapper.updateById(any(Permission.class))).thenReturn(1);

        permissionDTO.setPermissionName("用户列表更新");
        permissionDTO.setDescription("更新后的描述");

        // When
        Permission result = permissionService.updatePermission(1L, permissionDTO);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getPermissionName()).isEqualTo("用户列表更新");
        verify(permissionMapper).updateById(any(Permission.class));
    }

    @Test
    @DisplayName("更新权限 - 权限不存在")
    void updatePermission_PermissionNotExists_ShouldThrowException() {
        // Given
        when(permissionMapper.selectById(1L)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> permissionService.updatePermission(1L, permissionDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("权限不存在");
    }

    @Test
    @DisplayName("更新权限 - 修改权限编码且已存在")
    void updatePermission_ChangePermissionCodeExists_ShouldThrowException() {
        // Given
        Permission existingPermission = new Permission();
        existingPermission.setId(1L);
        existingPermission.setPermissionCode("old:code");

        Permission anotherPermission = new Permission();
        anotherPermission.setId(2L);
        anotherPermission.setPermissionCode("user:list");

        when(permissionMapper.selectById(1L)).thenReturn(existingPermission);
        when(permissionMapper.selectByPermissionCode("user:list")).thenReturn(anotherPermission);

        // When & Then
        assertThatThrownBy(() -> permissionService.updatePermission(1L, permissionDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("权限编码已存在");
    }

    @Test
    @DisplayName("删除权限 - 正常流程")
    void deletePermission_WithValidId_ShouldDeletePermission() {
        // Given
        when(permissionMapper.selectById(1L)).thenReturn(permission);
        when(permissionMapper.deleteById(1L)).thenReturn(1);

        // When
        permissionService.deletePermission(1L);

        // Then
        verify(permissionMapper).deleteById(1L);
    }

    @Test
    @DisplayName("删除权限 - 权限不存在")
    void deletePermission_PermissionNotExists_ShouldThrowException() {
        // Given
        when(permissionMapper.selectById(1L)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> permissionService.deletePermission(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("权限不存在");
    }
}
