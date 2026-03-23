package com.superdata.service.impl;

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
import org.junit.jupiter.api.BeforeEach;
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

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("角色服务实现类测试")
class RoleServiceImplTest {

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private RolePermissionMapper rolePermissionMapper;

    @Mock
    private PermissionMapper permissionMapper;

    @InjectMocks
    private RoleServiceImpl roleService;

    private Role testRole;
    private RoleDTO testRoleDTO;
    private Permission testPermission;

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

        testPermission = new Permission();
        testPermission.setId(1L);
        testPermission.setPermissionName("测试权限");
        testPermission.setPermissionCode("test:permission");
    }

    @Nested
    @DisplayName("分页查询角色列表测试")
    class GetPageTests {

        @Test
        @DisplayName("正常分页查询 - 无条件查询")
        void getPage_WithoutConditions_ShouldReturnPageResult() {
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(10);

            Page<Role> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(testRole));
            page.setTotal(1);

            when(roleMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(permissionMapper.selectPermissionsByRoleId(anyLong())).thenReturn(Collections.emptyList());

            PageResult<Role> result = roleService.getPage(query);

            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
            assertThat(result.getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("正常分页查询 - 带关键字搜索")
        void getPage_WithKeyword_ShouldReturnFilteredResults() {
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(10);
            query.setKeyword("测试");

            Page<Role> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(testRole));
            page.setTotal(1);

            when(roleMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(permissionMapper.selectPermissionsByRoleId(anyLong())).thenReturn(Collections.emptyList());

            PageResult<Role> result = roleService.getPage(query);

            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
        }

        @Test
        @DisplayName("分页查询 - 空结果")
        void getPage_WithNoResults_ShouldReturnEmptyPage() {
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(10);

            Page<Role> page = new Page<>(1, 10);
            page.setRecords(Collections.emptyList());
            page.setTotal(0);

            when(roleMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            PageResult<Role> result = roleService.getPage(query);

            assertThat(result).isNotNull();
            assertThat(result.getRecords()).isEmpty();
            assertThat(result.getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("分页查询 - 带状态过滤")
        void getPage_WithStatus_ShouldReturnFilteredResults() {
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(10);
            query.setStatus(1);

            Page<Role> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(testRole));
            page.setTotal(1);

            when(roleMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(permissionMapper.selectPermissionsByRoleId(anyLong())).thenReturn(Collections.emptyList());

            PageResult<Role> result = roleService.getPage(query);

            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("获取所有启用状态角色测试")
    class GetAllRolesTests {

        @Test
        @DisplayName("正常获取所有启用角色")
        void getAllRoles_ShouldReturnActiveRoles() {
            List<Role> roles = Collections.singletonList(testRole);
            when(roleMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(roles);

            List<Role> result = roleService.getAllRoles();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getRoleCode()).isEqualTo("TEST_ROLE");
        }

        @Test
        @DisplayName("获取所有启用角色 - 无启用角色")
        void getAllRoles_WithNoActiveRoles_ShouldReturnEmptyList() {
            when(roleMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

            List<Role> result = roleService.getAllRoles();

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("创建角色测试")
    class CreateRoleTests {

        @Test
        @DisplayName("正常创建角色 - 不带权限")
        void createRole_WithoutPermissions_ShouldCreateSuccessfully() {
            when(roleMapper.selectByRoleCode(anyString())).thenReturn(null);
            when(roleMapper.insert(any(Role.class))).thenAnswer(invocation -> {
                Role role = invocation.getArgument(0);
                role.setId(1L);
                return 1;
            });

            Role result = roleService.createRole(testRoleDTO);

            assertThat(result).isNotNull();
            assertThat(result.getRoleCode()).isEqualTo("TEST_ROLE");
            verify(roleMapper).insert(any(Role.class));
            verify(rolePermissionMapper, never()).insert(any());
        }

        @Test
        @DisplayName("正常创建角色 - 带权限")
        void createRole_WithPermissions_ShouldCreateSuccessfully() {
            testRoleDTO.setPermissionIds(Arrays.asList(1L, 2L));

            when(roleMapper.selectByRoleCode(anyString())).thenReturn(null);
            when(roleMapper.insert(any(Role.class))).thenAnswer(invocation -> {
                Role role = invocation.getArgument(0);
                role.setId(1L);
                return 1;
            });

            Role result = roleService.createRole(testRoleDTO);

            assertThat(result).isNotNull();
            verify(rolePermissionMapper, times(2)).insert(any(RolePermission.class));
        }

        @Test
        @DisplayName("创建角色失败 - 角色编码已存在")
        void createRole_WhenRoleCodeExists_ShouldThrowException() {
            when(roleMapper.selectByRoleCode("TEST_ROLE")).thenReturn(testRole);

            assertThatThrownBy(() -> roleService.createRole(testRoleDTO))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("角色编码已存在");

            verify(roleMapper, never()).insert(any());
        }

        @Test
        @DisplayName("创建角色 - 默认状态为1")
        void createRole_WithoutStatus_ShouldSetDefaultStatus() {
            testRoleDTO.setStatus(null);

            when(roleMapper.selectByRoleCode(anyString())).thenReturn(null);
            when(roleMapper.insert(any(Role.class))).thenAnswer(invocation -> {
                Role role = invocation.getArgument(0);
                role.setId(1L);
                assertThat(role.getStatus()).isEqualTo(1);
                return 1;
            });

            roleService.createRole(testRoleDTO);
        }
    }

    @Nested
    @DisplayName("更新角色测试")
    class UpdateRoleTests {

        @Test
        @DisplayName("正常更新角色")
        void updateRole_WhenRoleExists_ShouldUpdateSuccessfully() {
            when(roleMapper.selectById(1L)).thenReturn(testRole);
            when(roleMapper.updateById(any(Role.class))).thenReturn(1);

            Role result = roleService.updateRole(1L, testRoleDTO);

            assertThat(result).isNotNull();
            assertThat(result.getRoleName()).isEqualTo("测试角色");
            verify(roleMapper).updateById(any(Role.class));
        }

        @Test
        @DisplayName("更新角色失败 - 角色不存在")
        void updateRole_WhenRoleNotExists_ShouldThrowException() {
            when(roleMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> roleService.updateRole(999L, testRoleDTO))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("角色不存在");

            verify(roleMapper, never()).updateById(any());
        }

        @Test
        @DisplayName("更新角色失败 - 新角色编码已被占用")
        void updateRole_WhenNewRoleCodeExists_ShouldThrowException() {
            Role existingRole = new Role();
            existingRole.setId(2L);
            existingRole.setRoleCode("EXISTING_ROLE");

            testRoleDTO.setRoleCode("EXISTING_ROLE");

            when(roleMapper.selectById(1L)).thenReturn(testRole);
            when(roleMapper.selectByRoleCode("EXISTING_ROLE")).thenReturn(existingRole);

            assertThatThrownBy(() -> roleService.updateRole(1L, testRoleDTO))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("角色编码已存在");
        }

        @Test
        @DisplayName("更新角色 - 更新权限")
        void updateRole_WithNewPermissions_ShouldUpdatePermissions() {
            testRoleDTO.setPermissionIds(Arrays.asList(1L, 2L));

            when(roleMapper.selectById(1L)).thenReturn(testRole);
            when(roleMapper.updateById(any(Role.class))).thenReturn(1);
            doNothing().when(rolePermissionMapper).deleteByRoleId(anyLong());

            Role result = roleService.updateRole(1L, testRoleDTO);

            assertThat(result).isNotNull();
            verify(rolePermissionMapper).deleteByRoleId(1L);
            verify(rolePermissionMapper, times(2)).insert(any(RolePermission.class));
        }
    }

    @Nested
    @DisplayName("删除角色测试")
    class DeleteRoleTests {

        @Test
        @DisplayName("正常删除角色")
        void deleteRole_WhenRoleExists_ShouldDeleteSuccessfully() {
            when(roleMapper.selectById(1L)).thenReturn(testRole);
            doNothing().when(rolePermissionMapper).deleteByRoleId(1L);
            when(roleMapper.deleteById(1L)).thenReturn(1);

            roleService.deleteRole(1L);

            verify(rolePermissionMapper).deleteByRoleId(1L);
            verify(roleMapper).deleteById(1L);
        }

        @Test
        @DisplayName("删除角色失败 - 角色不存在")
        void deleteRole_WhenRoleNotExists_ShouldThrowException() {
            when(roleMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> roleService.deleteRole(999L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("角色不存在");

            verify(roleMapper, never()).deleteById(any());
        }

        @Test
        @DisplayName("删除角色失败 - 不能删除超级管理员角色")
        void deleteRole_WhenRoleIsAdmin_ShouldThrowException() {
            Role adminRole = new Role();
            adminRole.setId(1L);
            adminRole.setRoleCode("ADMIN");

            when(roleMapper.selectById(1L)).thenReturn(adminRole);

            assertThatThrownBy(() -> roleService.deleteRole(1L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("不能删除超级管理员角色");

            verify(roleMapper, never()).deleteById(any());
        }
    }

    @Nested
    @DisplayName("更新角色权限测试")
    class UpdateRolePermissionsTests {

        @Test
        @DisplayName("正常更新角色权限")
        void updateRolePermissions_WithValidPermissionIds_ShouldUpdateSuccessfully() {
            List<Long> permissionIds = Arrays.asList(1L, 2L);

            doNothing().when(rolePermissionMapper).deleteByRoleId(anyLong());

            roleService.updateRolePermissions(1L, permissionIds);

            verify(rolePermissionMapper).deleteByRoleId(1L);
            verify(rolePermissionMapper, times(2)).insert(any(RolePermission.class));
        }

        @Test
        @DisplayName("更新角色权限 - 清空所有权限")
        void updateRolePermissions_WithEmptyPermissionIds_ShouldClearPermissions() {
            doNothing().when(rolePermissionMapper).deleteByRoleId(anyLong());

            roleService.updateRolePermissions(1L, Collections.emptyList());

            verify(rolePermissionMapper).deleteByRoleId(1L);
            verify(rolePermissionMapper, never()).insert(any());
        }
    }

    @Nested
    @DisplayName("获取角色详情（含权限）测试")
    class GetRoleWithPermissionsTests {

        @Test
        @DisplayName("正常获取角色详情 - 角色存在")
        void getRoleWithPermissions_WhenRoleExists_ShouldReturnRoleWithPermissions() {
            List<Permission> permissions = Collections.singletonList(testPermission);
            when(roleMapper.selectById(1L)).thenReturn(testRole);
            when(permissionMapper.selectPermissionsByRoleId(1L)).thenReturn(permissions);

            Role result = roleService.getRoleWithPermissions(1L);

            assertThat(result).isNotNull();
            assertThat(result.getRoleCode()).isEqualTo("TEST_ROLE");
            assertThat(result.getPermissions()).hasSize(1);
        }

        @Test
        @DisplayName("获取角色详情 - 角色不存在")
        void getRoleWithPermissions_WhenRoleNotExists_ShouldReturnNull() {
            when(roleMapper.selectById(999L)).thenReturn(null);

            Role result = roleService.getRoleWithPermissions(999L);

            assertThat(result).isNull();
        }
    }
}
