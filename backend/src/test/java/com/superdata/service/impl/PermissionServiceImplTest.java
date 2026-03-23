package com.superdata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.superdata.common.PageResult;
import com.superdata.dto.PageQuery;
import com.superdata.dto.PermissionDTO;
import com.superdata.entity.Permission;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.PermissionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("权限服务实现类测试")
class PermissionServiceImplTest {

    @Mock
    private PermissionMapper permissionMapper;

    @InjectMocks
    private PermissionServiceImpl permissionService;

    private Permission testPermission;
    private PermissionDTO testPermissionDTO;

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
    }

    @Nested
    @DisplayName("分页查询权限列表测试")
    class GetPageTests {

        @Test
        @DisplayName("正常分页查询 - 无条件查询")
        void getPage_WithoutConditions_ShouldReturnPageResult() {
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(10);

            Page<Permission> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(testPermission));
            page.setTotal(1);

            when(permissionMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            PageResult<Permission> result = permissionService.getPage(query);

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

            Page<Permission> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(testPermission));
            page.setTotal(1);

            when(permissionMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            PageResult<Permission> result = permissionService.getPage(query);

            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
        }

        @Test
        @DisplayName("分页查询 - 带状态过滤")
        void getPage_WithStatus_ShouldReturnFilteredResults() {
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(10);
            query.setStatus(1);

            Page<Permission> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(testPermission));
            page.setTotal(1);

            when(permissionMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            PageResult<Permission> result = permissionService.getPage(query);

            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
        }

        @Test
        @DisplayName("分页查询 - 空结果")
        void getPage_WithNoResults_ShouldReturnEmptyPage() {
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(10);

            Page<Permission> page = new Page<>(1, 10);
            page.setRecords(Collections.emptyList());
            page.setTotal(0);

            when(permissionMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            PageResult<Permission> result = permissionService.getPage(query);

            assertThat(result).isNotNull();
            assertThat(result.getRecords()).isEmpty();
            assertThat(result.getTotal()).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("获取所有启用状态权限测试")
    class GetAllPermissionsTests {

        @Test
        @DisplayName("正常获取所有启用权限")
        void getAllPermissions_ShouldReturnActivePermissions() {
            List<Permission> permissions = Collections.singletonList(testPermission);
            when(permissionMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(permissions);

            List<Permission> result = permissionService.getAllPermissions();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getPermissionCode()).isEqualTo("test:permission");
        }

        @Test
        @DisplayName("获取所有启用权限 - 无启用权限")
        void getAllPermissions_WithNoActivePermissions_ShouldReturnEmptyList() {
            when(permissionMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

            List<Permission> result = permissionService.getAllPermissions();

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("创建权限测试")
    class CreatePermissionTests {

        @Test
        @DisplayName("正常创建权限")
        void createPermission_ShouldCreateSuccessfully() {
            when(permissionMapper.selectByPermissionCode(anyString())).thenReturn(null);
            when(permissionMapper.insert(any(Permission.class))).thenAnswer(invocation -> {
                Permission permission = invocation.getArgument(0);
                permission.setId(1L);
                return 1;
            });

            Permission result = permissionService.createPermission(testPermissionDTO);

            assertThat(result).isNotNull();
            assertThat(result.getPermissionCode()).isEqualTo("test:permission");
            assertThat(result.getPermissionName()).isEqualTo("测试权限");
            verify(permissionMapper).insert(any(Permission.class));
        }

        @Test
        @DisplayName("创建权限失败 - 权限编码已存在")
        void createPermission_WhenPermissionCodeExists_ShouldThrowException() {
            when(permissionMapper.selectByPermissionCode("test:permission")).thenReturn(testPermission);

            assertThatThrownBy(() -> permissionService.createPermission(testPermissionDTO))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("权限编码已存在");

            verify(permissionMapper, never()).insert(any());
        }

        @Test
        @DisplayName("创建权限 - 默认状态为1")
        void createPermission_WithoutStatus_ShouldSetDefaultStatus() {
            testPermissionDTO.setStatus(null);

            when(permissionMapper.selectByPermissionCode(anyString())).thenReturn(null);
            when(permissionMapper.insert(any(Permission.class))).thenAnswer(invocation -> {
                Permission permission = invocation.getArgument(0);
                permission.setId(1L);
                assertThat(permission.getStatus()).isEqualTo(1);
                return 1;
            });

            permissionService.createPermission(testPermissionDTO);
        }
    }

    @Nested
    @DisplayName("更新权限测试")
    class UpdatePermissionTests {

        @Test
        @DisplayName("正常更新权限")
        void updatePermission_WhenPermissionExists_ShouldUpdateSuccessfully() {
            when(permissionMapper.selectById(1L)).thenReturn(testPermission);
            when(permissionMapper.updateById(any(Permission.class))).thenReturn(1);

            Permission result = permissionService.updatePermission(1L, testPermissionDTO);

            assertThat(result).isNotNull();
            assertThat(result.getPermissionName()).isEqualTo("测试权限");
            verify(permissionMapper).updateById(any(Permission.class));
        }

        @Test
        @DisplayName("更新权限失败 - 权限不存在")
        void updatePermission_WhenPermissionNotExists_ShouldThrowException() {
            when(permissionMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> permissionService.updatePermission(999L, testPermissionDTO))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("权限不存在");

            verify(permissionMapper, never()).updateById(any());
        }

        @Test
        @DisplayName("更新权限失败 - 新权限编码已被占用")
        void updatePermission_WhenNewPermissionCodeExists_ShouldThrowException() {
            Permission existingPermission = new Permission();
            existingPermission.setId(2L);
            existingPermission.setPermissionCode("EXISTING_CODE");

            testPermissionDTO.setPermissionCode("EXISTING_CODE");

            when(permissionMapper.selectById(1L)).thenReturn(testPermission);
            when(permissionMapper.selectByPermissionCode("EXISTING_CODE")).thenReturn(existingPermission);

            assertThatThrownBy(() -> permissionService.updatePermission(1L, testPermissionDTO))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("权限编码已存在");
        }
    }

    @Nested
    @DisplayName("删除权限测试")
    class DeletePermissionTests {

        @Test
        @DisplayName("正常删除权限")
        void deletePermission_WhenPermissionExists_ShouldDeleteSuccessfully() {
            when(permissionMapper.selectById(1L)).thenReturn(testPermission);
            when(permissionMapper.deleteById(1L)).thenReturn(1);

            permissionService.deletePermission(1L);

            verify(permissionMapper).deleteById(1L);
        }

        @Test
        @DisplayName("删除权限失败 - 权限不存在")
        void deletePermission_WhenPermissionNotExists_ShouldThrowException() {
            when(permissionMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> permissionService.deletePermission(999L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("权限不存在");

            verify(permissionMapper, never()).deleteById(any());
        }
    }
}
