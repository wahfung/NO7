package com.superdata.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.superdata.common.PageResult;
import com.superdata.dto.PageQuery;
import com.superdata.dto.UserDTO;
import com.superdata.entity.User;
import com.superdata.entity.UserRole;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.UserMapper;
import com.superdata.mapper.UserRoleMapper;
import com.superdata.service.impl.UserServiceImpl;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * UserService 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserService 单元测试")
class UserServiceTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private UserRoleMapper userRoleMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    /**
     * 创建测试用户
     */
    private User createTestUser(Long id, String username) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setPassword("encodedPassword");
        user.setNickname("测试用户");
        user.setEmail("test@example.com");
        user.setPhone("13800138000");
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        return user;
    }

    /**
     * 创建测试UserDTO
     */
    private UserDTO createTestUserDTO(String username) {
        UserDTO dto = new UserDTO();
        dto.setUsername(username);
        dto.setPassword("password123");
        dto.setNickname("测试用户");
        dto.setEmail("test@example.com");
        dto.setPhone("13800138000");
        dto.setStatus(1);
        dto.setRoleIds(Arrays.asList(1L, 2L));
        return dto;
    }

    @Nested
    @DisplayName("分页查询用户测试")
    class GetPageTests {

        @Test
        @DisplayName("正常查询 - 无筛选条件")
        void getPage_WithoutFilters_ReturnsPageResult() {
            // Given
            PageQuery query = new PageQuery();
            Page<User> page = new Page<>(1, 10);
            page.setRecords(Arrays.asList(createTestUser(1L, "user1"), createTestUser(2L, "user2")));
            page.setTotal(2);

            when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(userRoleMapper.selectRoleIdsByUserId(anyLong())).thenReturn(Arrays.asList(1L, 2L));
            when(userMapper.selectRoleCodesByUserId(anyLong())).thenReturn(Arrays.asList("ADMIN", "USER"));
            when(userMapper.selectPermissionsByUserId(anyLong())).thenReturn(Arrays.asList("user:list", "user:create"));

            // When
            PageResult<User> result = userService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(2);
            assertThat(result.getTotal()).isEqualTo(2);
            assertThat(result.getCurrent()).isEqualTo(1);
            assertThat(result.getSize()).isEqualTo(10);
            
            result.getRecords().forEach(user -> {
                assertThat(user.getPassword()).isNull();
            });

            verify(userMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("正常查询 - 有关键字筛选")
        void getPage_WithKeyword_ReturnsFilteredResult() {
            // Given
            PageQuery query = new PageQuery();
            query.setKeyword("admin");
            
            Page<User> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(createTestUser(1L, "admin")));
            page.setTotal(1);

            when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(userRoleMapper.selectRoleIdsByUserId(anyLong())).thenReturn(Collections.singletonList(1L));
            when(userMapper.selectRoleCodesByUserId(anyLong())).thenReturn(Collections.singletonList("ADMIN"));
            when(userMapper.selectPermissionsByUserId(anyLong())).thenReturn(Collections.singletonList("*:*"));

            // When
            PageResult<User> result = userService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
            assertThat(result.getTotal()).isEqualTo(1);
            verify(userMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("正常查询 - 有状态筛选")
        void getPage_WithStatus_ReturnsFilteredResult() {
            // Given
            PageQuery query = new PageQuery();
            query.setStatus(1);
            
            Page<User> page = new Page<>(1, 10);
            page.setRecords(Collections.singletonList(createTestUser(1L, "activeUser")));
            page.setTotal(1);

            when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
            when(userRoleMapper.selectRoleIdsByUserId(anyLong())).thenReturn(Collections.emptyList());
            when(userMapper.selectRoleCodesByUserId(anyLong())).thenReturn(Collections.emptyList());
            when(userMapper.selectPermissionsByUserId(anyLong())).thenReturn(Collections.emptyList());

            // When
            PageResult<User> result = userService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).hasSize(1);
            assertThat(result.getTotal()).isEqualTo(1);
            verify(userMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        }

        @Test
        @DisplayName("边缘情况 - 无数据时返回空列表")
        void getPage_EmptyData_ReturnsEmptyResult() {
            // Given
            PageQuery query = new PageQuery();
            Page<User> page = new Page<>(1, 10);
            page.setRecords(Collections.emptyList());
            page.setTotal(0);

            when(userMapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

            // When
            PageResult<User> result = userService.getPage(query);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getRecords()).isEmpty();
            assertThat(result.getTotal()).isEqualTo(0);
            verify(userMapper, times(1)).selectPage(any(Page.class), any(LambdaQueryWrapper.class));
        }
    }

    @Nested
    @DisplayName("根据用户名查询用户测试")
    class GetByUsernameTests {

        @Test
        @DisplayName("正常查询 - 用户存在")
        void getByUsername_UserExists_ReturnsUser() {
            // Given
            String username = "testUser";
            User expectedUser = createTestUser(1L, username);
            when(userMapper.selectByUsername(username)).thenReturn(expectedUser);

            // When
            User result = userService.getByUsername(username);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getUsername()).isEqualTo(username);
            verify(userMapper, times(1)).selectByUsername(username);
        }

        @Test
        @DisplayName("边缘情况 - 用户不存在时返回null")
        void getByUsername_UserNotExists_ReturnsNull() {
            // Given
            String username = "nonExistentUser";
            when(userMapper.selectByUsername(username)).thenReturn(null);

            // When
            User result = userService.getByUsername(username);

            // Then
            assertThat(result).isNull();
            verify(userMapper, times(1)).selectByUsername(username);
        }

        @Test
        @DisplayName("边缘情况 - 用户名为空时返回null")
        void getByUsername_EmptyUsername_ReturnsNull() {
            // Given
            String username = "";
            when(userMapper.selectByUsername(username)).thenReturn(null);

            // When
            User result = userService.getByUsername(username);

            // Then
            assertThat(result).isNull();
            verify(userMapper, times(1)).selectByUsername(username);
        }
    }

    @Nested
    @DisplayName("创建用户测试")
    class CreateUserTests {

        @Test
        @DisplayName("正常创建 - 用户不存在")
        void createUser_NewUser_Success() {
            // Given
            UserDTO dto = createTestUserDTO("newUser");
            when(userMapper.selectByUsername(dto.getUsername())).thenReturn(null);
            when(passwordEncoder.encode(dto.getPassword())).thenReturn("encodedPassword");
            when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                user.setId(1L);
                return 1;
            });

            // When
            User result = userService.createUser(dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getUsername()).isEqualTo("newUser");
            assertThat(result.getPassword()).isNull();
            assertThat(result.getStatus()).isEqualTo(1);

            verify(userMapper, times(1)).selectByUsername(dto.getUsername());
            verify(passwordEncoder, times(1)).encode(dto.getPassword());
            verify(userMapper, times(1)).insert(any(User.class));
            verify(userRoleMapper, times(1)).deleteByUserId(1L);
            verify(userRoleMapper, times(2)).insert(any(UserRole.class));
        }

        @Test
        @DisplayName("异常测试 - 用户名已存在")
        void createUser_UsernameExists_ThrowsBusinessException() {
            // Given
            UserDTO dto = createTestUserDTO("existingUser");
            when(userMapper.selectByUsername(dto.getUsername())).thenReturn(createTestUser(1L, "existingUser"));

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> userService.createUser(dto));
            assertThat(exception.getMessage()).isEqualTo("用户名已存在");

            verify(userMapper, times(1)).selectByUsername(dto.getUsername());
            verify(userMapper, never()).insert(any(User.class));
        }

        @Test
        @DisplayName("正常创建 - 不分配角色")
        void createUser_WithoutRoles_Success() {
            // Given
            UserDTO dto = createTestUserDTO("userWithoutRoles");
            dto.setRoleIds(null);
            
            when(userMapper.selectByUsername(dto.getUsername())).thenReturn(null);
            when(passwordEncoder.encode(dto.getPassword())).thenReturn("encodedPassword");
            when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                user.setId(1L);
                return 1;
            });

            // When
            User result = userService.createUser(dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(1L);
            assertThat(result.getPassword()).isNull();

            verify(userMapper, times(1)).insert(any(User.class));
            verify(userRoleMapper, never()).deleteByUserId(anyLong());
            verify(userRoleMapper, never()).insert(any(UserRole.class));
        }
    }

    @Nested
    @DisplayName("更新用户测试")
    class UpdateUserTests {

        @Test
        @DisplayName("正常更新 - 用户存在且用户名不变")
        void updateUser_UserExistsSameUsername_Success() {
            // Given
            Long userId = 1L;
            User existingUser = createTestUser(userId, "originalUser");
            UserDTO dto = createTestUserDTO("originalUser");
            dto.setNickname("更新后的昵称");

            when(userMapper.selectById(userId)).thenReturn(existingUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            // When
            User result = userService.updateUser(userId, dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getNickname()).isEqualTo("更新后的昵称");
            assertThat(result.getPassword()).isNull();

            verify(userMapper, times(1)).selectById(userId);
            verify(userMapper, never()).selectByUsername(anyString());
            verify(userMapper, times(1)).updateById(any(User.class));
        }

        @Test
        @DisplayName("正常更新 - 修改用户名且新用户名可用")
        void updateUser_ChangeUsernameAvailable_Success() {
            // Given
            Long userId = 1L;
            User existingUser = createTestUser(userId, "originalUser");
            UserDTO dto = createTestUserDTO("newUsername");

            when(userMapper.selectById(userId)).thenReturn(existingUser);
            when(userMapper.selectByUsername("newUsername")).thenReturn(null);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            // When
            User result = userService.updateUser(userId, dto);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getUsername()).isEqualTo("newUsername");
            assertThat(result.getPassword()).isNull();

            verify(userMapper, times(1)).selectById(userId);
            verify(userMapper, times(1)).selectByUsername("newUsername");
            verify(userMapper, times(1)).updateById(any(User.class));
        }

        @Test
        @DisplayName("异常测试 - 用户不存在")
        void updateUser_UserNotExists_ThrowsBusinessException() {
            // Given
            Long userId = 999L;
            UserDTO dto = createTestUserDTO("testUser");
            when(userMapper.selectById(userId)).thenReturn(null);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> userService.updateUser(userId, dto));
            assertThat(exception.getMessage()).isEqualTo("用户不存在");

            verify(userMapper, times(1)).selectById(userId);
            verify(userMapper, never()).updateById(any(User.class));
        }

        @Test
        @DisplayName("异常测试 - 新用户名已存在")
        void updateUser_NewUsernameExists_ThrowsBusinessException() {
            // Given
            Long userId = 1L;
            User existingUser = createTestUser(userId, "originalUser");
            UserDTO dto = createTestUserDTO("existingUsername");

            when(userMapper.selectById(userId)).thenReturn(existingUser);
            when(userMapper.selectByUsername("existingUsername")).thenReturn(createTestUser(2L, "existingUsername"));

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> userService.updateUser(userId, dto));
            assertThat(exception.getMessage()).isEqualTo("用户名已存在");

            verify(userMapper, times(1)).selectById(userId);
            verify(userMapper, times(1)).selectByUsername("existingUsername");
            verify(userMapper, never()).updateById(any(User.class));
        }
    }

    @Nested
    @DisplayName("删除用户测试")
    class DeleteUserTests {

        @Test
        @DisplayName("正常删除 - 用户存在且非管理员")
        void deleteUser_NonAdminUser_Success() {
            // Given
            Long userId = 2L;
            User user = createTestUser(userId, "regularUser");
            when(userMapper.selectById(userId)).thenReturn(user);

            // When
            userService.deleteUser(userId);

            // Then
            verify(userMapper, times(1)).selectById(userId);
            verify(userRoleMapper, times(1)).deleteByUserId(userId);
            verify(userMapper, times(1)).deleteById(userId);
        }

        @Test
        @DisplayName("异常测试 - 用户不存在")
        void deleteUser_UserNotExists_ThrowsBusinessException() {
            // Given
            Long userId = 999L;
            when(userMapper.selectById(userId)).thenReturn(null);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> userService.deleteUser(userId));
            assertThat(exception.getMessage()).isEqualTo("用户不存在");

            verify(userMapper, times(1)).selectById(userId);
            verify(userRoleMapper, never()).deleteByUserId(anyLong());
            verify(userMapper, never()).deleteById(anyLong());
        }

        @Test
        @DisplayName("异常测试 - 不能删除管理员账户")
        void deleteUser_AdminUser_ThrowsBusinessException() {
            // Given
            Long userId = 1L;
            User adminUser = createTestUser(userId, "admin");
            when(userMapper.selectById(userId)).thenReturn(adminUser);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> userService.deleteUser(userId));
            assertThat(exception.getMessage()).isEqualTo("不能删除管理员账户");

            verify(userMapper, times(1)).selectById(userId);
            verify(userRoleMapper, never()).deleteByUserId(anyLong());
            verify(userMapper, never()).deleteById(anyLong());
        }
    }

    @Nested
    @DisplayName("更新用户状态测试")
    class UpdateStatusTests {

        @Test
        @DisplayName("正常更新 - 启用/禁用普通用户")
        void updateStatus_RegularUser_Success() {
            // Given
            Long userId = 2L;
            User user = createTestUser(userId, "regularUser");
            when(userMapper.selectById(userId)).thenReturn(user);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            // When
            userService.updateStatus(userId, 0);

            // Then
            verify(userMapper, times(1)).selectById(userId);
            verify(userMapper, times(1)).updateById(any(User.class));
        }

        @Test
        @DisplayName("异常测试 - 用户不存在")
        void updateStatus_UserNotExists_ThrowsBusinessException() {
            // Given
            Long userId = 999L;
            when(userMapper.selectById(userId)).thenReturn(null);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> userService.updateStatus(userId, 0));
            assertThat(exception.getMessage()).isEqualTo("用户不存在");

            verify(userMapper, times(1)).selectById(userId);
            verify(userMapper, never()).updateById(any(User.class));
        }

        @Test
        @DisplayName("异常测试 - 不能禁用管理员账户")
        void updateStatus_DisableAdmin_ThrowsBusinessException() {
            // Given
            Long userId = 1L;
            User adminUser = createTestUser(userId, "admin");
            when(userMapper.selectById(userId)).thenReturn(adminUser);

            // When & Then
            BusinessException exception = assertThrows(BusinessException.class, () -> userService.updateStatus(userId, 0));
            assertThat(exception.getMessage()).isEqualTo("不能禁用管理员账户");

            verify(userMapper, times(1)).selectById(userId);
            verify(userMapper, never()).updateById(any(User.class));
        }

        @Test
        @DisplayName("正常更新 - 可以启用管理员账户")
        void updateStatus_EnableAdmin_Success() {
            // Given
            Long userId = 1L;
            User adminUser = createTestUser(userId, "admin");
            adminUser.setStatus(0);
            when(userMapper.selectById(userId)).thenReturn(adminUser);
            when(userMapper.updateById(any(User.class))).thenReturn(1);

            // When
            userService.updateStatus(userId, 1);

            // Then
            verify(userMapper, times(1)).selectById(userId);
            verify(userMapper, times(1)).updateById(any(User.class));
        }
    }

    @Nested
    @DisplayName("更新用户角色测试")
    class UpdateUserRolesTests {

        @Test
        @DisplayName("正常更新 - 分配多个角色")
        void updateUserRoles_WithRoleIds_Success() {
            // Given
            Long userId = 1L;
            List<Long> roleIds = Arrays.asList(1L, 2L, 3L);

            // When
            userService.updateUserRoles(userId, roleIds);

            // Then
            verify(userRoleMapper, times(1)).deleteByUserId(userId);
            verify(userRoleMapper, times(3)).insert(any(UserRole.class));
        }

        @Test
        @DisplayName("正常更新 - 清空角色")
        void updateUserRoles_EmptyRoleIds_Success() {
            // Given
            Long userId = 1L;
            List<Long> roleIds = Collections.emptyList();

            // When
            userService.updateUserRoles(userId, roleIds);

            // Then
            verify(userRoleMapper, times(1)).deleteByUserId(userId);
            verify(userRoleMapper, never()).insert(any(UserRole.class));
        }

        @Test
        @DisplayName("正常更新 - null角色列表")
        void updateUserRoles_NullRoleIds_Success() {
            // Given
            Long userId = 1L;
            List<Long> roleIds = null;

            // When
            userService.updateUserRoles(userId, roleIds);

            // Then
            verify(userRoleMapper, times(1)).deleteByUserId(userId);
            verify(userRoleMapper, never()).insert(any(UserRole.class));
        }
    }
}
