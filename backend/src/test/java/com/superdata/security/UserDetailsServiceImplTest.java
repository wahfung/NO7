package com.superdata.security;

import com.superdata.entity.User;
import com.superdata.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("用户详情服务实现层测试")
class UserDetailsServiceImplTest {

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserDetailsServiceImpl userDetailsService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setPassword("encodedPassword");
        user.setStatus(1);
    }

    @Test
    @DisplayName("根据用户名加载用户 - 正常流程")
    void loadUserByUsername_WithValidUser_ShouldReturnUserDetails() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("USER", "ADMIN"));
        when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Arrays.asList("user:list", "user:create"));

        // When
        UserDetails result = userDetailsService.loadUserByUsername("testuser");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("testuser");
        assertThat(result.getPassword()).isEqualTo("encodedPassword");
        assertThat(result.getAuthorities()).hasSize(4); // 2 roles + 2 permissions
        assertThat(result.getAuthorities())
                .extracting("authority")
                .contains("ROLE_USER", "ROLE_ADMIN", "user:list", "user:create");
    }

    @Test
    @DisplayName("根据用户名加载用户 - 用户不存在")
    void loadUserByUsername_UserNotExists_ShouldThrowException() {
        // Given
        when(userMapper.selectByUsername("nonexistent")).thenReturn(null);

        // When & Then
        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("nonexistent"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("用户不存在: nonexistent");
    }

    @Test
    @DisplayName("根据用户名加载用户 - 用户被禁用")
    void loadUserByUsername_UserDisabled_ShouldThrowException() {
        // Given
        user.setStatus(0);
        when(userMapper.selectByUsername("testuser")).thenReturn(user);

        // When & Then
        assertThatThrownBy(() -> userDetailsService.loadUserByUsername("testuser"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("用户已被禁用: testuser");
    }

    @Test
    @DisplayName("根据用户名加载用户 - 用户无角色和权限")
    void loadUserByUsername_UserWithoutRolesAndPermissions_ShouldReturnUserDetails() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Collections.emptyList());
        when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Collections.emptyList());

        // When
        UserDetails result = userDetailsService.loadUserByUsername("testuser");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getAuthorities()).isEmpty();
    }

    @Test
    @DisplayName("根据用户名加载用户 - 只有角色没有权限")
    void loadUserByUsername_UserWithRolesOnly_ShouldReturnUserDetails() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("USER"));
        when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Collections.emptyList());

        // When
        UserDetails result = userDetailsService.loadUserByUsername("testuser");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getAuthorities()).hasSize(1);
        assertThat(result.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_USER");
    }

    @Test
    @DisplayName("根据用户名加载用户 - 只有权限没有角色")
    void loadUserByUsername_UserWithPermissionsOnly_ShouldReturnUserDetails() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Collections.emptyList());
        when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Arrays.asList("user:list", "user:delete"));

        // When
        UserDetails result = userDetailsService.loadUserByUsername("testuser");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getAuthorities()).hasSize(2);
        assertThat(result.getAuthorities())
                .extracting("authority")
                .containsExactly("user:list", "user:delete");
    }

    @Test
    @DisplayName("角色前缀 - 确保角色添加了ROLE_前缀")
    void loadUserByUsername_RolePrefix_ShouldHaveRolePrefix() {
        // Given
        when(userMapper.selectByUsername("testuser")).thenReturn(user);
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(Arrays.asList("ADMIN"));
        when(userMapper.selectPermissionsByUserId(1L)).thenReturn(Collections.emptyList());

        // When
        UserDetails result = userDetailsService.loadUserByUsername("testuser");

        // Then
        List<SimpleGrantedAuthority> authorities = (List<SimpleGrantedAuthority>) result.getAuthorities();
        assertThat(authorities.get(0).getAuthority()).isEqualTo("ROLE_ADMIN");
    }
}
