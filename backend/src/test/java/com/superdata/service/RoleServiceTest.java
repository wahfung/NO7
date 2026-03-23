package com.superdata.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.superdata.common.PageResult;
import com.superdata.dto.PageQuery;
import com.superdata.dto.RoleDTO;
import com.superdata.entity.Permission;
import com.superdata.entity.Role;
import com.superdata.entity.RolePermission;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.PermissionMapper;
import com.superdata.mapper.RoleMapper;
import com.superdata.mapper.RolePermissionMapper;
import com.superdata.service.impl.RoleServiceImpl;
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
 * RoleService 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("RoleService 单元测试")
class RoleServiceTest {

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private RolePermissionMapper rolePermissionMapper;

    @Mock
    private PermissionMapper permissionMapper;

    @InjectMocks
    private RoleServiceImpl roleService;

    /**
     * 创建测试角色
     */
    private Role createTestRole(Long id, String roleCode, String roleName) {
        Role role = new Role();
        role.setId(id);
        role.setRoleCode(roleCode);
        role.setRoleName(roleName);
        role.setDescription("描述信息");
        role.setStatus(1);
        role.setCreatedAt(LocalDateTime.now());
        role.setUpdatedAt(LocalDateTime.now());
        return role;
    }

    /**
     * 创建测试RoleDTO
     */
    private RoleDTO createTestRoleDTO(String roleCode, String roleName) {
        RoleDTO dto = new RoleDTO();
        dto.setRoleCode(roleCode);
        dto.setRoleName(roleName);
        dto.setDescription("描述信息");
        dto.setStatus(1);
        dto.setPermissionIds(Arrays.asList(1L, 2L, 3L));
        return dto;
    }

    /**
     * 创建测试权限
     */
    private Permission createTestPermission(Long id, String name, String code) {
        Permission permission = new Permission();
        permission.setId(id);
        permission.setName(name);
        permission.setCode(code);
        permission.setType(1);
        permission.setStatus(1);
        return permission;
    }

    @Nested
    @DisplayName("分页查询角色测试")
    class GetPageTests {

        @Test
        @DisplayName("正常查询 - 无筛选条件")
        void getPage_WithoutFilters_ReturnsPageResult() {
            // Given
            PageQuery query = new PageQuery();
            Page<Role> page = new Page<>(1, 10);
            page.setRecords(Arrays.asList(
                    createTestRole(1L, "ADMIN", "超级管理员"),
                    createTestRole(2L, "USER", "普通用户")
            ));
            page.setTotal(2);

            when(roleMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(permissionMapper.selectPermissionsByRoleId(anyLong())).thenReturn(Arrays.asList(
                    createTestPermission(1L, "用户列表", "user:list"),
                    createTestPermission(2L, "创建用户", "user:create")
            ));

            // When
            PageResult<Role> result = roleService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(2);
            assertThat(result.getTotal()).isEqualTo(2);
            assertThat(result.getCurrent()).isEqualTo(1);
            assertThat(result.getSize()).isEqualTo(10);

            result.getRecords().forEach(role -> {
                assertThat(role.getPermissions()).isNotNull();
                assertThat(role.getPermissions()).hasSize(2);
            });

            verify(roleMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
            verify(permissionMapper, times(2)).selectPermissionsByRoleId(anyLong());
        }

        @Test
        @DisplayName("正常查询 - 有关键字筛选")
        void getPage_WithKeyword_ReturnsFilteredResult() {
            // Given
            PageQuery query = new PageQuery();
            query.setKeyword("ADMIN");

            Page<Role> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(createTestRole(1L, "ADMIN", "超级管理员")));
            page.setTotal(1);

            when(roleMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(permissionMapper.selectPermissionsByRoleId(1L)).thenReturn(Collections.singletonList(
                    createTestPermission(1L, "所有权限", "*:*")
            ));

            // When
            PageResult<Role> result = roleService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
            assertThat(result.getTotal()).isEqualTo(1);
            assertThat(result.getRecords().get(0).getRoleCode()).isEqualTo("ADMIN");
            verify(roleMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("正常查询 - 有状态筛选")
        void getPage_WithStatus_ReturnsFilteredResult() {
            // Given
            PageQuery query = new PageQuery();
            query.setStatus(1);

            Page<Role> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(createTestRole(1L, "ACTIVE", "启用角色")));
            page.setTotal(1);

            when(roleMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(permissionMapper.selectPermissionsByRoleId(1L)).thenReturn(Collections.emptyList());

            // When
            PageResult<Role> result = roleService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
            assertThat(result.getTotal()).isEqualTo(1);
            verify(roleMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("边缘情况 - 无数据时返回空列表")
        void getPage_EmptyData_ReturnsEmptyResult() {
            // Given
            PageQuery query = new PageQuery();
            Page<Role> page = new Page<>(1, 10);
            page.setRecords(Collections.emptyList());
            page.setTotal(0);

            when(roleMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            // When
            PageResult<Role> result = roleService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).isEmpty();
            assertThat(result.getTotal()).isEqualTo(0);
            verify(roleMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
            verify(permissionMapper, never()).selectPermissionsByRoleId(anyLong());
        }
    }

    @Nested
    @DisplayName("获取所有角色测试")
    class GetAllRolesTests {

        @Test
        @DisplayName("正常查询 - 返回所有启用角色")
        void getAllRoles_HasData_ReturnsRoleList() {
            // Given
            List<Role> expectedRoles = Arrays.asList(
                    createTestRole(1L, "ADMIN", "超级管理员"),
                    createTestRole(2L, "USER", "普通用户")
            );
            when(roleMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(expectedRoles);

            // When
            List<Role> result = roleService.getAllRoles();

            // Then
            assertThat(result).isNotNull();
            assertThat(result).hasSize(2);
            assertThat(result).extracting(Role::getRoleCode).containsExactly("ADMIN", "USER");
            verify(roleMapper, times(1)).selectList(any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("边缘情况 - 无启用角色时返回空列表")
        void getAllRoles_EmptyData_ReturnsEmptyList() {
            // Given
            when(roleMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

            // When
            List<Role> result = roleService.getAllRoles();

            // Then
            assertThat(result).isNotNull();
            assertThat(result).isEmpty();
            verify(roleMapper, times(1)).selectList(any(LambdaQueryWrapper.class));
        }
    }

    @Nested
    @DisplayName("创建角色测试")
    class CreateRoleTests {

        @Test
        @DisplayName("正常创建 - 角色编码不存在")
        void createRole_NewRole_Success() {
            // Given
            RoleDTO dto = createTestRoleDTO("NEW_ROLE", "新角色");
            when(roleMapper.selectByRoleCode(dto.getRoleCode())).thenReturn(null);
            when(roleMapper.insert(any(Role.class))).thenAnswer(invocation -> {
                Role role = invocation.getArgument(0);
                role.setId(1L);
                return 1;
            });

            // When
            Role result = roleService.createRole(dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getRoleCode()).isEqualTo("NEW_ROLE");
            assertThat(result.getRoleName()).isEqualTo("新角色");
            assertThat(result.getStatus()).isEqualTo(1);

            verify(roleMapper, times(1)).selectByRoleCode(dto.getRoleCode());
            verify(roleMapper, times(1)).insert(any(Role.class));
            verify(rolePermissionMapper, times(1)).deleteByRoleId(1L);
            verify(rolePermissionMapper, times(3)).insert(any(RolePermission.class));
        }

        @Test
        @DisplayName("异常测试 - 角色编码已存在")
        void createRole_RoleCodeExists_ThrowsBusinessException() {
            // Given
            RoleDTO dto = createTestRoleDTO("EXISTING", "已存在角色");
            when(roleMapper.selectByRoleCode(dto.getRoleCode())).thenReturn(createTestRole(1L, "EXISTING", "已存在"));

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> roleService.createRole(dto));
            assertThat(exception.getMessage()).isEqualTo("角色编码已存在");

            verify(roleMapper, times(1)).selectByRoleCode(dto.getRoleCode());
            verify(roleMapper, never()).insert(any(Role.class));
        }

        @Test
        @DisplayName("正常创建 - 不分配权限")
        void createRole_WithoutPermissions_Success() {
            // Given
            RoleDTO dto = createTestRoleDTO("ROLE_NO_PERM", "无权限角色");
            dto.setPermissionIds(null);

            when(roleMapper.selectByRoleCode(dto.getRoleCode())).thenReturn(null);
            when(roleMapper.insert(any(Role.class))).thenAnswer(invocation -> {
                Role role = invocation.getArgument(0);
                role.setId(1L);
                return 1;
            });

            // When
            Role result = roleService.createRole(dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);

            verify(roleMapper, times(1)).insert(any(Role.class));
            verify(rolePermissionMapper, never()).deleteByRoleId(anyLong());
            verify(rolePermissionMapper, never()).insert(any(RolePermission.class));
        }
    }

    @Nested
    @DisplayName("更新角色测试")
    class UpdateRoleTests {

        @Test
        @DisplayName("正常更新 - 角色存在且编码不变")
        void updateRole_RoleExistsSameCode_Success() {
            // Given
            Long roleId = 1L;
            Role existingRole = createTestRole(roleId, "ORIGINAL", "原始名称");
            RoleDTO dto = createTestRoleDTO("ORIGINAL", "更新后名称");

            when(roleMapper.selectById(roleId)).thenReturn(existingRole);
            when(roleMapper.updateById(any(Role.class))).thenReturn(1);

            // When
            Role result = roleService.updateRole(roleId, dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRoleName()).isEqualTo("更新后名称");
            assertThat(result.getRoleCode()).isEqualTo("ORIGINAL");

            verify(roleMapper, times(1)).selectById(roleId);
            verify(roleMapper, never()).selectByRoleCode(anyString());
            verify(roleMapper, times(1)).updateById(any(Role.class));
        }

        @Test
        @DisplayName("正常更新 - 修改编码且新编码可用")
        void updateRole_ChangeCodeAvailable_Success() {
            // Given
            Long roleId = 1L;
            Role existingRole = createTestRole(roleId, "ORIGINAL", "原始名称");
            RoleDTO dto = createTestRoleDTO("NEW_CODE", "新名称");

            when(roleMapper.selectById(roleId)).thenReturn(existingRole);
            when(roleMapper.selectByRoleCode("NEW_CODE")).thenReturn(null);
            when(roleMapper.updateById(any(Role.class))).thenReturn(1);

            // When
            Role result = roleService.updateRole(roleId, dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRoleCode()).isEqualTo("NEW_CODE");
            assertThat(result.getRoleName()).isEqualTo("新名称");

            verify(roleMapper, times(1)).selectById(roleId);
            verify(roleMapper, times(1)).selectByRoleCode("NEW_CODE");
            verify(roleMapper, times(1)).updateById(any(Role.class));
        }

        @Test
        @DisplayName("异常测试 - 角色不存在")
        void updateRole_RoleNotExists_ThrowsBusinessException() {
            // Given
            Long roleId = 999L;
            RoleDTO dto = createTestRoleDTO("TEST", "测试");
            when(roleMapper.selectById(roleId)).thenReturn(null);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> roleService.updateRole(roleId, dto));
            assertThat(exception.getMessage()).isEqualTo("角色不存在");

            verify(roleMapper, times(1)).selectById(roleId);
            verify(roleMapper, never()).updateById(any(Role.class));
        }

        @Test
        @DisplayName("异常测试 - 新编码已存在")
        void updateRole_NewCodeExists_ThrowsBusinessException() {
            // Given
            Long roleId = 1L;
            Role existingRole = createTestRole(roleId, "ORIGINAL", "原始名称");
            RoleDTO dto = createTestRoleDTO("EXISTING", "新名称");

            when(roleMapper.selectById(roleId)).thenReturn(existingRole);
            when(roleMapper.selectByRoleCode("EXISTING")).thenReturn(createTestRole(2L, "EXISTING", "已存在"));

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> roleService.updateRole(roleId, dto));
            assertThat(exception.getMessage()).isEqualTo("角色编码已存在");

            verify(roleMapper, times(1)).selectById(roleId);
            verify(roleMapper, times(1)).selectByRoleCode("EXISTING");
            verify(roleMapper, never()).updateById(any(Role.class));
        }
    }

    @Nested
    @DisplayName("删除角色测试")
    class DeleteRoleTests {

        @Test
        @DisplayName("正常删除 - 角色存在且非管理员")
        void deleteRole_NonAdminRole_Success() {
            // Given
            Long roleId = 2L;
            Role role = createTestRole(roleId, "USER", "普通用户");
            when(roleMapper.selectById(roleId)).thenReturn(role);

            // When
            roleService.deleteRole(roleId);

            // Then
            verify(roleMapper, times(1)).selectById(roleId);
            verify(rolePermissionMapper, times(1)).deleteByRoleId(roleId);
            verify(roleMapper, times(1)).deleteById(roleId);
        }

        @Test
        @DisplayName("异常测试 - 角色不存在")
        void deleteRole_RoleNotExists_ThrowsBusinessException() {
            // Given
            Long roleId = 999L;
            when(roleMapper.selectById(roleId)).thenReturn(null);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> roleService.deleteRole(roleId));
            assertThat(exception.getMessage()).isEqualTo("角色不存在");

            verify(roleMapper, times(1)).selectById(roleId);
            verify(rolePermissionMapper, never()).deleteByRoleId(anyLong());
            verify(roleMapper, never()).deleteById(anyLong());
        }

        @Test
        @DisplayName("异常测试 - 不能删除管理员角色")
        void deleteRole_AdminRole_ThrowsBusinessException() {
            // Given
            Long roleId = 1L;
            Role adminRole = createTestRole(roleId, "ADMIN", "超级管理员");
            when(roleMapper.selectById(roleId)).thenReturn(adminRole);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> roleService.deleteRole(roleId));
            assertThat(exception.getMessage()).isEqualTo("不能删除超级管理员角色");

            verify(roleMapper, times(1)).selectById(roleId);
            verify(rolePermissionMapper, never()).deleteByRoleId(anyLong());
            verify(roleMapper, never()).deleteById(anyLong());
        }
    }

    @Nested
    @DisplayName("更新角色权限测试")
    class UpdateRolePermissionsTests {

        @Test
        @DisplayName("正常更新 - 分配多个权限")
        void updateRolePermissions_WithPermissionIds_Success() {
            // Given
            Long roleId = 1L;
            List<Long> permissionIds = Arrays.asList(1L, 2L, 3L, 4L);

            // When
            roleService.updateRolePermissions(roleId, permissionIds);

            // Then
            verify(rolePermissionMapper, times(1)).deleteByRoleId(roleId);
            verify(rolePermissionMapper, times(4)).insert(any(RolePermission.class));
        }

        @Test
        @DisplayName("正常更新 - 清空权限")
        void updateRolePermissions_EmptyPermissionIds_Success() {
            // Given
            Long roleId = 1L;
            List<Long> permissionIds = Collections.emptyList();

            // When
            roleService.updateRolePermissions(roleId, permissionIds);

            // Then
            verify(rolePermissionMapper, times(1)).deleteByRoleId(roleId);
            verify(rolePermissionMapper, never()).insert(any(RolePermission.class));
        }

        @Test
        @DisplayName("正常更新 - null权限列表")
        void updateRolePermissions_NullPermissionIds_Success() {
            // Given
            Long roleId = 1L;
            List<Long> permissionIds = null;

            // When
            roleService.updateRolePermissions(roleId, permissionIds);

            // Then
            verify(rolePermissionMapper, times(1)).deleteByRoleId(roleId);
            verify(rolePermissionMapper, never()).insert(any(RolePermission.class));
        }
    }

    @Nested
    @DisplayName("获取角色带权限测试")
    class GetRoleWithPermissionsTests {

        @Test
        @DisplayName("正常查询 - 角色有权限")
        void getRoleWithPermissions_RoleHasPermissions_ReturnsRole() {
            // Given
            Long roleId = 1L;
            Role role = createTestRole(roleId, "ADMIN", "超级管理员");
            List<Permission> permissions = Arrays.asList(
                    createTestPermission(1L, "用户管理", "user:*"),
                    createTestPermission(2L, "角色管理", "role:*")
            );

            when(roleMapper.selectById(roleId)).thenReturn(role);
            when(permissionMapper.selectPermissionsByRoleId(roleId)).thenReturn(permissions);

            // When
            Role result = roleService.getRoleWithPermissions(roleId);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(roleId);
            assertThat(result.getPermissions()).isNotNull();
            assertThat(result.getPermissions()).hasSize(2);
            assertThat(result.getPermissions()).extracting(Permission::getCode).containsExactly("user:*", "role:*");

            verify(roleMapper, times(1)).selectById(roleId);
            verify(permissionMapper, times(1)).selectPermissionsByRoleId(roleId);
        }

        @Test
        @DisplayName("正常查询 - 角色无权限")
        void getRoleWithPermissions_RoleNoPermissions_ReturnsRole() {
            // Given
            Long roleId = 1L;
            Role role = createTestRole(roleId, "GUEST", "访客");

            when(roleMapper.selectById(roleId)).thenReturn(role);
            when(permissionMapper.selectPermissionsByRoleId(roleId)).thenReturn(Collections.emptyList());

            // When
            Role result = roleService.getRoleWithPermissions(roleId);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getPermissions()).isNotNull();
            assertThat(result.getPermissions()).isEmpty();

            verify(roleMapper, times(1)).selectById(roleId);
            verify(permissionMapper, times(1)).selectPermissionsByRoleId(roleId);
        }

        @Test
        @DisplayName("边缘情况 - 角色不存在")
        void getRoleWithPermissions_RoleNotExists_ReturnsNull() {
            // Given
            Long roleId = 999L;
            when(roleMapper.selectById(roleId)).thenReturn(null);

            // When
            Role result = roleService.getRoleWithPermissions(roleId);

            // Then
            assertThat(result).isNull();

            verify(roleMapper, times(1)).selectById(roleId);
            verify(permissionMapper, never()).selectPermissionsByRoleId(anyLong());
        }
    }
}
