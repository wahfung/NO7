import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, VueWrapper } from '@vue/test-utils'
import { createTestingPinia } from '@pinia/testing'
import { useRoute } from 'vue-router'
import MainLayout from '@/components/MainLayout.vue'
import { useAuthStore } from '@/stores/auth'
import type { UserInfo } from '@/types'

// Mock Vue Router - 完整模拟
const mockPush = vi.fn()
vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal() as any
  return {
    ...actual,
    useRoute: vi.fn(),
    useRouter: () => ({
      push: mockPush
    }),
    createRouter: actual.createRouter,
    createWebHistory: actual.createWebHistory
  }
})

// Mock Element Plus
vi.mock('element-plus', () => ({
  ElMessageBox: {
    confirm: vi.fn()
  },
  ElContainer: { name: 'ElContainer' },
  ElAside: { name: 'ElAside' },
  ElMenu: { name: 'ElMenu' },
  ElMenuItem: { name: 'ElMenuItem' },
  ElSubMenu: { name: 'ElSubMenu' },
  ElHeader: { name: 'ElHeader' },
  ElBreadcrumb: { name: 'ElBreadcrumb' },
  ElBreadcrumbItem: { name: 'ElBreadcrumbItem' },
  ElDropdown: { name: 'ElDropdown' },
  ElDropdownMenu: { name: 'ElDropdownMenu' },
  ElDropdownItem: { name: 'ElDropdownItem' },
  ElAvatar: { name: 'ElAvatar' },
  ElMain: { name: 'ElMain' },
  ElIcon: { name: 'ElIcon' }
}))

describe('MainLayout', () => {
  let wrapper: VueWrapper<any>
  let authStore: ReturnType<typeof useAuthStore>

  beforeEach(() => {
    vi.clearAllMocks()
    
    vi.mocked(useRoute).mockReturnValue({
      path: '/',
      meta: { title: '仪表盘' }
    } as any)
    
    const pinia = createTestingPinia({
      stubActions: false
    })
    
    authStore = useAuthStore()
    
    wrapper = mount(MainLayout, {
      global: {
        plugins: [pinia],
        stubs: {
          'el-icon': true,
          'el-container': true,
          'el-aside': true,
          'el-menu': true,
          'el-menu-item': true,
          'el-sub-menu': true,
          'el-header': true,
          'el-breadcrumb': true,
          'el-breadcrumb-item': true,
          'el-dropdown': true,
          'el-dropdown-menu': true,
          'el-dropdown-item': true,
          'el-avatar': true,
          'el-main': true,
          'router-view': true,
          'transition': true,
          'DataAnalysis': true,
          'Odometer': true,
          'Setting': true,
          'User': true,
          'UserFilled': true,
          'Key': true,
          'Expand': true,
          'Fold': true,
          'ArrowDown': true,
          'SwitchButton': true
        }
      }
    })
  })

  it('组件正确挂载', () => {
    expect(wrapper.exists()).toBe(true)
  })

  it('侧边栏默认展开状态', () => {
    const vm = wrapper.vm as any
    expect(vm.isCollapsed).toBe(false)
  })

  it('点击折叠按钮切换侧边栏状态', async () => {
    const vm = wrapper.vm as any
    expect(vm.isCollapsed).toBe(false)
    
    vm.isCollapsed = true
    await wrapper.vm.$nextTick()
    expect(vm.isCollapsed).toBe(true)
    
    vm.isCollapsed = false
    await wrapper.vm.$nextTick()
    expect(vm.isCollapsed).toBe(false)
  })

  it('显示用户信息', () => {
    const mockUserInfo: UserInfo = {
      id: 1,
      username: 'admin',
      nickname: '管理员',
      email: 'admin@example.com',
      avatar: '',
      permissions: [],
      roles: []
    }
    
    authStore.userInfo = mockUserInfo
    const vm = wrapper.vm as any
    
    expect(vm.userInfo).toEqual(mockUserInfo)
  })

  it('没有用户权限时隐藏系统管理菜单', () => {
    authStore.userInfo = {
      id: 1,
      username: 'user',
      nickname: '普通用户',
      email: 'user@example.com',
      avatar: '',
      permissions: [],
      roles: []
    } as UserInfo
    
    const vm = wrapper.vm as any
    expect(vm.canAccessSystem).toBe(false)
  })

  it('有用户管理权限时显示系统管理菜单', () => {
    authStore.userInfo = {
      id: 1,
      username: 'admin',
      nickname: '管理员',
      email: 'admin@example.com',
      avatar: '',
      permissions: ['user:list'],
      roles: []
    } as UserInfo
    
    const vm = wrapper.vm as any
    expect(vm.canAccessSystem).toBe(true)
  })

  it('hasPermission 正确调用 authStore 的方法', () => {
    authStore.userInfo = {
      id: 1,
      username: 'admin',
      nickname: '管理员',
      email: 'admin@example.com',
      avatar: '',
      permissions: ['user:list', 'role:list'],
      roles: []
    } as UserInfo
    
    const vm = wrapper.vm as any
    expect(vm.hasPermission('user:list')).toBe(true)
    expect(vm.hasPermission('user:delete')).toBe(false)
  })
})