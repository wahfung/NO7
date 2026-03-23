package com.superdata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.superdata.common.PageResult;
import com.superdata.dto.PageQuery;
import com.superdata.dto.UserDTO;
import com.superdata.entity.User;
import com.superdata.entity.UserRole;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.UserMapper;
import com.superdata.mapper.UserRoleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("用户服务实现类测试")
class UserServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private UserRoleMapper userRoleMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    private User testUser;
    private UserDTO testUserDTO;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setPassword("encodedPassword");
        testUser.setNickname("测试用户");
        testUser.setEmail("test@example.com");
        testUser.setPhone("13800138000");
        testUser.setStatus(1);
        testUser.setCreatedAt(LocalDateTime.now());
        testUser.setUpdatedAt(LocalDateTime.now());

        testUserDTO = new UserDTO();
        testUserDTO.setUsername("testuser");
        testUserDTO.setPassword("password123");
        testUserDTO.setNickname("测试用户");
        testUserDTO.setEmail("test@example.com");
        testUserDTO.setPhone("13800138000");
        testUserDTO.setStatus(1);
    }

    @Nested
    @DisplayName("分页查询用户列表测试")
    class GetPageTests {

        @Test
        @DisplayName("正常分页查询 - 无条件查询")
        void getPage_WithoutConditions_ShouldReturnPageResult() {
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(10);

            Page<User> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(testUser));
            page.setTotal(1);

            when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(userRoleMapper.selectRoleIdsByUserId(anyLong())).thenReturn(Collections.emptyList());
            when(userMapper.selectRoleCodesByUserId(anyLong())).thenReturn(Collections.emptyList());
            when(userMapper.selectPermissionsByUserId(anyLong())).thenReturn(Collections.emptyList());

            PageResult<User> result = userService.getPage(query);

            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
            assertThat(result.getTotal()).isEqualTo(1);
            assertThat(result.getRecords().get(0).getPassword()).isNull();
            verify(userMapper).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("正常分页查询 - 带关键字搜索")
        void getPage_WithKeyword_ShouldReturnFilteredResults() {
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(10);
            query.setKeyword("test");

            Page<User> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(testUser));
            page.setTotal(1);

            when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(userRoleMapper.selectRoleIdsByUserId(anyLong())).thenReturn(Collections.emptyList());
            when(userMapper.selectRoleCodesByUserId(anyLong())).thenReturn(Collections.emptyList());
            when(userMapper.selectPermissionsByUserId(anyLong())).thenReturn(Collections.emptyList());

            PageResult<User> result = userService.getPage(query);

            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
        }

        @Test
        @DisplayName("正常分页查询 - 带状态过滤")
        void getPage_WithStatus_ShouldReturnFilteredResults() {
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(10);
            query.setStatus(1);

            Page<User> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(testUser));
            page.setTotal(1);

            when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(userRoleMapper.selectRoleIdsByUserId(anyLong())).thenReturn(Collections.emptyList());
            when(userMapper.selectRoleCodesByUserId(anyLong())).thenReturn(Collections.emptyList());
            when(userMapper.selectPermissionsByUserId(anyLong())).thenReturn(Collections.emptyList());

            PageResult<User> result = userService.getPage(query);

            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
        }

        @Test
        @DisplayName("分页查询 - 空结果")
        void getPage_WithNoResults_ShouldReturnEmptyPage() {
            PageQuery query = new PageQuery();
            query.setPage(1);
            query.setSize(10);

            Page<User> page = new Page<>(1, 10);
            page.setRecords(Collections.emptyList());
            page.setTotal(0);

            when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            PageResult<User> result = userService.getPage(query);

            assertThat(result).isNotNull();
            assertThat(result.getRecords()).isEmpty();
            assertThat(result.getTotal()).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("根据用户名查询用户测试")
    class GetByUsernameTests {

        @Test
        @DisplayName("正常查询 - 用户存在")
        void getByUsername_WhenUserExists_ShouldReturnUser() {
            when(userMapper.selectByUsername("testuser")).thenReturn(testUser);

            User result = userService.getByUsername("testuser");

            assertThat(result).isNotNull();
            assertThat(result.getUsername()).isEqualTo("testuser");
            verify(userMapper).selectByUsername("testuser");
        }

        @Test
        @DisplayName("查询不存在用户 - 返回null")
        void getByUsername_WhenUserNotExists_ShouldReturnNull() {
            when(userMapper.selectByUsername("nonexistent")).thenReturn(null);

            User result = userService.getByUsername("nonexistent");

            assertThat(result).isNull();
        }
    }

    @Nested
    @DisplayName("创建用户测试")
    class CreateUserTests {

        @Test
        @DisplayName("正常创建用户 - 不带角色")
        void createUser_WithoutRoles_ShouldCreateSuccessfully() {
            when(userMapper.selectByUsername(anyString())).thenReturn(null);
            when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
            when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                user.setId(1L);
                return 1;
            });

            User result = userService.createUser(testUserDTO);

            assertThat(result).isNotNull();
            assertThat(result.getPassword()).isNull();
            assertThat(result.getUsername()).isEqualTo("testuser");
            verify(userMapper).insert(any(User.class));
            verify(userRoleMapper, never()).insert(any());
        }

        @Test
        @DisplayName("正常创建用户 - 带角色")
        void createUser_WithRoles_ShouldCreateSuccessfully() {
            testUserDTO.setRoleIds(Arrays.asList(1L, 2L));

            when(userMapper.selectByUsername(anyString())).thenReturn(null);
            when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
            when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                user.setId(1L);
                return 1;
            });

            User result = userService.createUser(testUserDTO);

            assertThat(result).isNotNull();
            verify(userRoleMapper, times(2)).insert(any(UserRole.class));
        }

        @Test
        @DisplayName("创建用户失败 - 用户名已存在")
        void createUser_WhenUsernameExists_ShouldThrowException() {
            when(userMapper.selectByUsername("testuser")).thenReturn(testUser);

            assertThatThrownBy(() -> userService.createUser(testUserDTO))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("用户名已存在");

            verify(userMapper, never()).insert(any());
        }

        @Test
        @DisplayName("创建用户 - 默认状态为1")
        void createUser_WithoutStatus_ShouldSetDefaultStatus() {
            testUserDTO.setStatus(null);

            when(userMapper.selectByUsername(anyString())).thenReturn(null);
            when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
            when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                user.setId(1L);
                assertThat(user.getStatus()).isEqualTo(1);
                return 1;
            });

            userService.createUser(testUserDTO);

            verify(userMapper).insert(any(User.class));
        }
    }

    @Nested
    @DisplayName("更新用户测试")
    class UpdateUserTests {

        @Test
        @DisplayName("正常更新用户 - 不修改密码")
        void updateUser_WithoutPasswordChange_ShouldUpdateSuccessfully() {
            testUserDTO.setPassword(null);

            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            User result = userService.updateUser(1L, testUserDTO);

            assertThat(result).isNotNull();
            assertThat(result.getPassword()).isNull();
            verify(passwordEncoder, never()).encode(anyString());
        }

        @Test
        @DisplayName("正常更新用户 - 修改密码")
        void updateUser_WithPasswordChange_ShouldUpdateSuccessfully() {
            testUserDTO.setPassword("newPassword123");

            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(passwordEncoder.encode("newPassword123")).thenReturn("newEncodedPassword");
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            User result = userService.updateUser(1L, testUserDTO);

            assertThat(result).isNotNull();
            verify(passwordEncoder).encode("newPassword123");
        }

        @Test
        @DisplayName("更新用户失败 - 用户不存在")
        void updateUser_WhenUserNotExists_ShouldThrowException() {
            when(userMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> userService.updateUser(999L, testUserDTO))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("用户不存在");

            verify(userMapper, never()).updateById(any());
        }

        @Test
        @DisplayName("更新用户失败 - 新用户名已被占用")
        void updateUser_WhenNewUsernameExists_ShouldThrowException() {
            User existingUser = new User();
            existingUser.setId(2L);
            existingUser.setUsername("newusername");

            testUserDTO.setUsername("newusername");

            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(userMapper.selectByUsername("newusername")).thenReturn(existingUser);

            assertThatThrownBy(() -> userService.updateUser(1L, testUserDTO))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("用户名已存在");
        }

        @Test
        @DisplayName("更新用户 - 更新角色")
        void updateUser_WithNewRoles_ShouldUpdateRoles() {
            testUserDTO.setRoleIds(Arrays.asList(1L, 2L));

            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);
            doNothing().when(userRoleMapper).deleteByUserId(anyLong());

            User result = userService.updateUser(1L, testUserDTO);

            assertThat(result).isNotNull();
            verify(userRoleMapper).deleteByUserId(1L);
            verify(userRoleMapper, times(2)).insert(any(UserRole.class));
        }
    }

    @Nested
    @DisplayName("删除用户测试")
    class DeleteUserTests {

        @Test
        @DisplayName("正常删除用户")
        void deleteUser_WhenUserExists_ShouldDeleteSuccessfully() {
            when(userMapper.selectById(1L)).thenReturn(testUser);
            doNothing().when(userRoleMapper).deleteByUserId(1L);
            when(userMapper.deleteById(1L)).thenReturn(1);

            userService.deleteUser(1L);

            verify(userRoleMapper).deleteByUserId(1L);
            verify(userMapper).deleteById(1L);
        }

        @Test
        @DisplayName("删除用户失败 - 用户不存在")
        void deleteUser_WhenUserNotExists_ShouldThrowException() {
            when(userMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> userService.deleteUser(999L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("用户不存在");

            verify(userMapper, never()).deleteById(any());
        }

        @Test
        @DisplayName("删除用户失败 - 不能删除管理员账户")
        void deleteUser_WhenUserIsAdmin_ShouldThrowException() {
            User adminUser = new User();
            adminUser.setId(1L);
            adminUser.setUsername("admin");

            when(userMapper.selectById(1L)).thenReturn(adminUser);

            assertThatThrownBy(() -> userService.deleteUser(1L))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("不能删除管理员账户");

            verify(userMapper, never()).deleteById(any());
        }
    }

    @Nested
    @DisplayName("更新用户角色测试")
    class UpdateUserRolesTests {

        @Test
        @DisplayName("正常更新用户角色")
        void updateUserRoles_WithValidRoleIds_ShouldUpdateSuccessfully() {
            List<Long> roleIds = Arrays.asList(1L, 2L);

            doNothing().when(userRoleMapper).deleteByUserId(anyLong());

            userService.updateUserRoles(1L, roleIds);

            verify(userRoleMapper).deleteByUserId(1L);
            verify(userRoleMapper, times(2)).insert(any(UserRole.class));
        }

        @Test
        @DisplayName("更新用户角色 - 清空所有角色")
        void updateUserRoles_WithEmptyRoleIds_ShouldClearRoles() {
            doNothing().when(userRoleMapper).deleteByUserId(anyLong());

            userService.updateUserRoles(1L, Collections.emptyList());

            verify(userRoleMapper).deleteByUserId(1L);
            verify(userRoleMapper, never()).insert(any());
        }

        @Test
        @DisplayName("更新用户角色 - 角色列表为null")
        void updateUserRoles_WithNullRoleIds_ShouldClearRoles() {
            doNothing().when(userRoleMapper).deleteByUserId(anyLong());

            userService.updateUserRoles(1L, null);

            verify(userRoleMapper).deleteByUserId(1L);
            verify(userRoleMapper, never()).insert(any());
        }
    }

    @Nested
    @DisplayName("更新用户状态测试")
    class UpdateStatusTests {

        @Test
        @DisplayName("正常更新用户状态 - 启用")
        void updateStatus_WhenUserExists_ShouldUpdateSuccessfully() {
            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            userService.updateStatus(1L, 1);

            verify(userMapper).updateById(any(User.class));
        }

        @Test
        @DisplayName("正常更新用户状态 - 禁用")
        void updateStatus_WhenDisablingUser_ShouldUpdateSuccessfully() {
            when(userMapper.selectById(1L)).thenReturn(testUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            userService.updateStatus(1L, 0);

            verify(userMapper).updateById(any(User.class));
        }

        @Test
        @DisplayName("更新状态失败 - 用户不存在")
        void updateStatus_WhenUserNotExists_ShouldThrowException() {
            when(userMapper.selectById(999L)).thenReturn(null);

            assertThatThrownBy(() -> userService.updateStatus(999L, 0))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("用户不存在");
        }

        @Test
        @DisplayName("更新状态失败 - 不能禁用管理员账户")
        void updateStatus_WhenDisablingAdmin_ShouldThrowException() {
            User adminUser = new User();
            adminUser.setId(1L);
            adminUser.setUsername("admin");
            adminUser.setStatus(1);

            when(userMapper.selectById(1L)).thenReturn(adminUser);

            assertThatThrownBy(() -> userService.updateStatus(1L, 0))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("不能禁用管理员账户");

            verify(userMapper, never()).updateById(any());
        }
    }
}
