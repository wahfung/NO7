package com.superdata.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.superdata.common.PageResult;
import com.superdata.dto.PageQuery;
import com.superdata.dto.RoleDTO;
import com.superdata.entity.Permission;
import com.superdata.entity.Role;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.PermissionMapper;
import com.superdata.mapper.RoleMapper;
import com.superdata.mapper.RolePermissionMapper;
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
@DisplayName("角色服务实现层测试")
class RoleServiceImplTest {

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private RolePermissionMapper rolePermissionMapper;

    @Mock
    private PermissionMapper permissionMapper;

    @InjectMocks
    private RoleServiceImpl roleService;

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
    @DisplayName("分页查询角色 - 正常流程")
    void getPage_WithKeywordAndStatus_ShouldReturnPageResult() {
        // Given
        PageQuery query = new PageQuery();
        query.setPage(1);
        query.setSize(10);
        query.setKeyword("USER");
        query.setStatus(1);

        Page<Role> page = new Page<>(1, 10);
        page.setRecords(Arrays.asList(role));
        page.setTotal(1L);

        Permission permission = new Permission();
        permission.setId(1L);
        permission.setPermissionCode("user:list");

        when(roleMapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(permissionMapper.selectPermissionsByRoleId(1L)).thenReturn(Arrays.asList(permission));

        // When
        PageResult<Role> result = roleService.getPage(query);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().get(0).getPermissions()).hasSize(1);
        verify(roleMapper).selectPage(any(Page.class), any());
    }

    @Test
    @DisplayName("分页查询角色 - 无查询条件")
    void getPage_WithoutConditions_ShouldReturnPageResult() {
        // Given
        PageQuery query = new PageQuery();
        query.setPage(1);
        query.setSize(10);

        Page<Role> page = new Page<>(1, 10);
        page.setRecords(Collections.emptyList());
        page.setTotal(0L);

        when(roleMapper.selectPage(any(Page.class), any())).thenReturn(page);

        // When
        PageResult<Role> result = roleService.getPage(query);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTotal()).isEqualTo(0L);
        assertThat(result.getRecords()).isEmpty();
    }

    @Test
    @DisplayName("获取所有启用的角色")
    void getAllRoles_ShouldReturnActiveRoles() {
        // Given
        Role role2 = new Role();
        role2.setId(2L);
        role2.setRoleCode("ADMIN");

        when(roleMapper.selectList(any())).thenReturn(Arrays.asList(role, role2));

        // When
        List<Role> result = roleService.getAllRoles();

        // Then
        assertThat(result).hasSize(2);
        verify(roleMapper).selectList(any());
    }

    @Test
    @DisplayName("创建角色 - 正常流程")
    void createRole_WithValidData_ShouldCreateRole() {
        // Given
        when(roleMapper.selectByRoleCode("USER")).thenReturn(null);
        when(roleMapper.insert(any(Role.class))).thenAnswer(invocation -> {
            Role r = invocation.getArgument(0);
            r.setId(1L);
            return 1;
        });

        // When
        Role result = roleService.createRole(roleDTO);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getRoleCode()).isEqualTo("USER");
        assertThat(result.getStatus()).isEqualTo(1);
        verify(roleMapper).insert(any(Role.class));
    }

    @Test
    @DisplayName("创建角色 - 角色编码已存在")
    void createRole_RoleCodeExists_ShouldThrowException() {
        // Given
        when(roleMapper.selectByRoleCode("USER")).thenReturn(role);

        // When & Then
        assertThatThrownBy(() -> roleService.createRole(roleDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("角色编码已存在");
        verify(roleMapper, never()).insert(any(Role.class));
    }

    @Test
    @DisplayName("创建角色 - 带权限ID")
    void createRole_WithPermissionIds_ShouldCreateRoleWithPermissions() {
        // Given
        roleDTO.setPermissionIds(Arrays.asList(1L, 2L));
        when(roleMapper.selectByRoleCode("USER")).thenReturn(null);
        when(roleMapper.insert(any(Role.class))).thenAnswer(invocation -> {
            Role r = invocation.getArgument(0);
            r.setId(1L);
            return 1;
        });
        when(rolePermissionMapper.insert(any())).thenReturn(1);

        // When
        Role result = roleService.createRole(roleDTO);

        // Then
        assertThat(result).isNotNull();
        verify(rolePermissionMapper, times(2)).insert(any());
    }

    @Test
    @DisplayName("创建角色 - 状态为空时默认为启用")
    void createRole_StatusNull_ShouldDefaultToActive() {
        // Given
        roleDTO.setStatus(null);
        when(roleMapper.selectByRoleCode("USER")).thenReturn(null);
        when(roleMapper.insert(any(Role.class))).thenAnswer(invocation -> {
            Role r = invocation.getArgument(0);
            r.setId(1L);
            return 1;
        });

        // When
        Role result = roleService.createRole(roleDTO);

        // Then
        assertThat(result.getStatus()).isEqualTo(1);
    }

    @Test
    @DisplayName("更新角色 - 正常流程")
    void updateRole_WithValidData_ShouldUpdateRole() {
        // Given
        Role existingRole = new Role();
        existingRole.setId(1L);
        existingRole.setRoleCode("USER");

        when(roleMapper.selectById(1L)).thenReturn(existingRole);
        when(roleMapper.selectByRoleCode("USER")).thenReturn(existingRole);
        when(roleMapper.updateById(any(Role.class))).thenReturn(1);

        // When
        Role result = roleService.updateRole(1L, roleDTO);

        // Then
        assertThat(result).isNotNull();
        verify(roleMapper).updateById(any(Role.class));
    }

    @Test
    @DisplayName("更新角色 - 角色不存在")
    void updateRole_RoleNotExists_ShouldThrowException() {
        // Given
        when(roleMapper.selectById(1L)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> roleService.updateRole(1L, roleDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("角色不存在");
    }

    @Test
    @DisplayName("更新角色 - 修改角色编码且已存在")
    void updateRole_ChangeRoleCodeExists_ShouldThrowException() {
        // Given
        Role existingRole = new Role();
        existingRole.setId(1L);
        existingRole.setRoleCode("OLD_CODE");

        Role anotherRole = new Role();
        anotherRole.setId(2L);
        anotherRole.setRoleCode("USER");

        when(roleMapper.selectById(1L)).thenReturn(existingRole);
        when(roleMapper.selectByRoleCode("USER")).thenReturn(anotherRole);

        // When & Then
        assertThatThrownBy(() -> roleService.updateRole(1L, roleDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("角色编码已存在");
    }

    @Test
    @DisplayName("删除角色 - 正常流程")
    void deleteRole_WithValidId_ShouldDeleteRole() {
        // Given
        when(roleMapper.selectById(1L)).thenReturn(role);
        when(rolePermissionMapper.deleteByRoleId(1L)).thenReturn(1);
        when(roleMapper.deleteById(1L)).thenReturn(1);

        // When
        roleService.deleteRole(1L);

        // Then
        verify(rolePermissionMapper).deleteByRoleId(1L);
        verify(roleMapper).deleteById(1L);
    }

    @Test
    @DisplayName("删除角色 - 角色不存在")
    void deleteRole_RoleNotExists_ShouldThrowException() {
        // Given
        when(roleMapper.selectById(1L)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> roleService.deleteRole(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("角色不存在");
    }

    @Test
    @DisplayName("删除角色 - 不能删除超级管理员角色")
    void deleteRole_AdminRole_ShouldThrowException() {
        // Given
        Role adminRole = new Role();
        adminRole.setId(1L);
        adminRole.setRoleCode("ADMIN");

        when(roleMapper.selectById(1L)).thenReturn(adminRole);

        // When & Then
        assertThatThrownBy(() -> roleService.deleteRole(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("不能删除超级管理员角色");
    }

    @Test
    @DisplayName("更新角色权限 - 正常流程")
    void updateRolePermissions_WithValidData_ShouldUpdatePermissions() {
        // Given
        List<Long> permissionIds = Arrays.asList(1L, 2L, 3L);
        when(rolePermissionMapper.deleteByRoleId(1L)).thenReturn(1);
        when(rolePermissionMapper.insert(any())).thenReturn(1);

        // When
        roleService.updateRolePermissions(1L, permissionIds);

        // Then
        verify(rolePermissionMapper).deleteByRoleId(1L);
        verify(rolePermissionMapper, times(3)).insert(any());
    }

    @Test
    @DisplayName("更新角色权限 - 空权限列表")
    void updateRolePermissions_WithEmptyPermissions_ShouldClearPermissions() {
        // Given
        when(rolePermissionMapper.deleteByRoleId(1L)).thenReturn(1);

        // When
        roleService.updateRolePermissions(1L, Collections.emptyList());

        // Then
        verify(rolePermissionMapper).deleteByRoleId(1L);
        verify(rolePermissionMapper, never()).insert(any());
    }

    @Test
    @DisplayName("更新角色权限 - null权限列表")
    void updateRolePermissions_WithNullPermissions_ShouldClearPermissions() {
        // Given
        when(rolePermissionMapper.deleteByRoleId(1L)).thenReturn(1);

        // When
        roleService.updateRolePermissions(1L, null);

        // Then
        verify(rolePermissionMapper).deleteByRoleId(1L);
        verify(rolePermissionMapper, never()).insert(any());
    }

    @Test
    @DisplayName("获取角色及权限 - 正常流程")
    void getRoleWithPermissions_WithValidId_ShouldReturnRoleWithPermissions() {
        // Given
        Permission permission = new Permission();
        permission.setId(1L);
        permission.setPermissionCode("user:list");

        when(roleMapper.selectById(1L)).thenReturn(role);
        when(permissionMapper.selectPermissionsByRoleId(1L)).thenReturn(Arrays.asList(permission));

        // When
        Role result = roleService.getRoleWithPermissions(1L);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getPermissions()).hasSize(1);
        assertThat(result.getPermissions().get(0).getPermissionCode()).isEqualTo("user:list");
    }

    @Test
    @DisplayName("获取角色及权限 - 角色不存在")
    void getRoleWithPermissions_RoleNotExists_ShouldReturnNull() {
        // Given
        when(roleMapper.selectById(1L)).thenReturn(null);

        // When
        Role result = roleService.getRoleWithPermissions(1L);

        // Then
        assertThat(result).isNull();
    }
}
