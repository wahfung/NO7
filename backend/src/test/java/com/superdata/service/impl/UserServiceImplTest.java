package com.superdata.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.superdata.common.PageResult;
import com.superdata.dto.PageQuery;
import com.superdata.dto.UserDTO;
import com.superdata.entity.User;
import com.superdata.exception.BusinessException;
import com.superdata.mapper.UserMapper;
import com.superdata.mapper.UserRoleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("用户服务实现层测试")
class UserServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private UserRoleMapper userRoleMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;
    private UserDTO userDTO;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setPassword("encodedPassword");
        user.setNickname("测试用户");
        user.setEmail("test@example.com");
        user.setPhone("13800138000");
        user.setStatus(1);

        userDTO = new UserDTO();
        userDTO.setUsername("testuser");
        userDTO.setPassword("password123");
        userDTO.setNickname("测试用户");
        userDTO.setEmail("test@example.com");
        userDTO.setPhone("13800138000");
        userDTO.setStatus(1);
    }

    @Test
    @DisplayName("分页查询用户 - 正常流程")
    void getPage_WithKeywordAndStatus_ShouldReturnPageResult() {
        // Given
        PageQuery query = new PageQuery();
        query.setPage(1);
        query.setSize(10);
        query.setKeyword("test");
        query.setStatus(1);

        Page<User> page = new Page<>(1, 10);
        page.setRecords(Arrays.asList(user));
        page.setTotal(1L);

        when(userMapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(userRoleMapper.selectRoleIdsByUserId(1L)).thenReturn(Arrays.asList(1L, 2L));
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("ADMIN", "USER"));
        when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Arrays.asList("user:list", "user:create"));

        // When
        PageResult<User> result = userService.getPage(query);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTotal()).isEqualTo(1L);
        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().get(0).getPassword()).isNull();
        verify(userMapper).selectPage(any(Page.class), any());
    }

    @Test
    @DisplayName("分页查询用户 - 无查询条件")
    void getPage_WithoutConditions_ShouldReturnPageResult() {
        // Given
        PageQuery query = new PageQuery();
        query.setPage(1);
        query.setSize(10);

        Page<User> page = new Page<>(1, 10);
        page.setRecords(Collections.emptyList());
        page.setTotal(0L);

        when(userMapper.selectPage(any(Page.class), any())).thenReturn(page);

        // When
        PageResult<User> result = userService.getPage(query);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getTotal()).isEqualTo(0L);
        assertThat(result.getRecords()).isEmpty();
    }

    @Test
    @DisplayName("根据用户名获取用户 - 用户存在")
    void getByUsername_UserExists_ShouldReturnUser() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(user);

        // When
        User result = userService.getByUsername("testuser");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("testuser");
        verify(userMapper).selectByUsername("testuser");
    }

    @Test
    @DisplayName("根据用户名获取用户 - 用户不存在")
    void getByUsername_UserNotExists_ShouldReturnNull() {
        // Given
        when(userMapper.selectByUsername("nonexistent")).thenReturn(null);

        // When
        User result = userService.getByUsername("nonexistent");

        // Then
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("创建用户 - 正常流程")
    void createUser_WithValidData_ShouldCreateUser() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(null);
        when(passwordEncoder.encode("password123")).thenReturn("encodedPassword");
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(1L);
            return 1;
        });

        // When
        User result = userService.createUser(userDTO);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUsername()).isEqualTo("testuser");
        assertThat(result.getPassword()).isNull();
        verify(userMapper).insert(any(User.class));
    }

    @Test
    @DisplayName("创建用户 - 用户名已存在")
    void createUser_UsernameExists_ShouldThrowException() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(user);

        // When & Then
        assertThatThrownBy(() -> userService.createUser(userDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户名已存在");
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    @DisplayName("创建用户 - 带角色ID")
    void createUser_WithRoleIds_ShouldCreateUserWithRoles() {
        // Given
        userDTO.setRoleIds(Arrays.asList(1L, 2L));
        when(userMapper.selectByUsername("testuser")).thenReturn(null);
        when(passwordEncoder.encode("password123")).thenReturn("encodedPassword");
        when(userMapper.insert(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(1L);
            return 1;
        });
        when(userRoleMapper.insert(any())).thenReturn(1);

        // When
        User result = userService.createUser(userDTO);

        // Then
        assertThat(result).isNotNull();
        verify(userRoleMapper, times(2)).insert(any());
    }

    @Test
    @DisplayName("更新用户 - 正常流程")
    void updateUser_WithValidData_ShouldUpdateUser() {
        // Given
        User existingUser = new User();
        existingUser.setId(1L);
        existingUser.setUsername("testuser");
        existingUser.setPassword("oldPassword");

        when(userMapper.selectById(1L)).thenReturn(existingUser);
        when(userMapper.selectByUsername("testuser")).thenReturn(existingUser);
        when(passwordEncoder.encode("newpassword")).thenReturn("newEncodedPassword");
        when(userMapper.updateById(any(User.class))).thenReturn(1);

        userDTO.setPassword("newpassword");

        // When
        User result = userService.updateUser(1L, userDTO);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getPassword()).isNull();
        verify(userMapper).updateById(any(User.class));
    }

    @Test
    @DisplayName("更新用户 - 用户不存在")
    void updateUser_UserNotExists_ShouldThrowException() {
        // Given
        when(userMapper.selectById(1L)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> userService.updateUser(1L, userDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户不存在");
    }

    @Test
    @DisplayName("更新用户 - 修改用户名且已存在")
    void updateUser_ChangeUsernameExists_ShouldThrowException() {
        // Given
        User existingUser = new User();
        existingUser.setId(1L);
        existingUser.setUsername("olduser");

        User anotherUser = new User();
        anotherUser.setId(2L);
        anotherUser.setUsername("testuser");

        when(userMapper.selectById(1L)).thenReturn(existingUser);
        when(userMapper.selectByUsername("testuser")).thenReturn(anotherUser);

        // When & Then
        assertThatThrownBy(() -> userService.updateUser(1L, userDTO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户名已存在");
    }

    @Test
    @DisplayName("删除用户 - 正常流程")
    void deleteUser_WithValidId_ShouldDeleteUser() {
        // Given
        when(userMapper.selectById(1L)).thenReturn(user);
        when(userRoleMapper.deleteByUserId(1L)).thenReturn(1);
        when(userMapper.deleteById(1L)).thenReturn(1);

        // When
        userService.deleteUser(1L);

        // Then
        verify(userRoleMapper).deleteByUserId(1L);
        verify(userMapper).deleteById(1L);
    }

    @Test
    @DisplayName("删除用户 - 用户不存在")
    void deleteUser_UserNotExists_ShouldThrowException() {
        // Given
        when(userMapper.selectById(1L)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> userService.deleteUser(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户不存在");
    }

    @Test
    @DisplayName("删除用户 - 不能删除管理员")
    void deleteUser_AdminUser_ShouldThrowException() {
        // Given
        User adminUser = new User();
        adminUser.setId(1L);
        adminUser.setUsername("admin");

        when(userMapper.selectById(1L)).thenReturn(adminUser);

        // When & Then
        assertThatThrownBy(() -> userService.deleteUser(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("不能删除管理员账户");
    }

    @Test
    @DisplayName("更新用户角色 - 正常流程")
    void updateUserRoles_WithValidData_ShouldUpdateRoles() {
        // Given
        List<Long> roleIds = Arrays.asList(1L, 2L);
        when(userRoleMapper.deleteByUserId(1L)).thenReturn(1);
        when(userRoleMapper.insert(any())).thenReturn(1);

        // When
        userService.updateUserRoles(1L, roleIds);

        // Then
        verify(userRoleMapper).deleteByUserId(1L);
        verify(userRoleMapper, times(2)).insert(any());
    }

    @Test
    @DisplayName("更新用户角色 - 空角色列表")
    void updateUserRoles_WithEmptyRoles_ShouldClearRoles() {
        // Given
        when(userRoleMapper.deleteByUserId(1L)).thenReturn(1);

        // When
        userService.updateUserRoles(1L, Collections.emptyList());

        // Then
        verify(userRoleMapper).deleteByUserId(1L);
        verify(userRoleMapper, never()).insert(any());
    }

    @Test
    @DisplayName("更新用户状态 - 正常流程")
    void updateStatus_WithValidData_ShouldUpdateStatus() {
        // Given
        when(userMapper.selectById(1L)).thenReturn(user);
        when(userMapper.updateById(any(User.class))).thenReturn(1);

        // When
        userService.updateStatus(1L, 0);

        // Then
        verify(userMapper).updateById(any(User.class));
    }

    @Test
    @DisplayName("更新用户状态 - 用户不存在")
    void updateStatus_UserNotExists_ShouldThrowException() {
        // Given
        when(userMapper.selectById(1L)).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> userService.updateStatus(1L, 0))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户不存在");
    }

    @Test
    @DisplayName("更新用户状态 - 不能禁用管理员")
    void updateStatus_DisableAdmin_ShouldThrowException() {
        // Given
        User adminUser = new User();
        adminUser.setId(1L);
        adminUser.setUsername("admin");

        when(userMapper.selectById(1L)).thenReturn(adminUser);

        // When & Then
        assertThatThrownBy(() -> userService.updateStatus(1L, 0))
                .isInstanceOf(BusinessException.class)
                .hasMessage("不能禁用管理员账户");
    }
}
