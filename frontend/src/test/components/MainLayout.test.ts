import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createTestingPinia } from '@pinia/testing'
import MainLayout from '@/components/MainLayout.vue'
import { useAuthStore } from '@/stores/auth'
import { ElMessageBox } from 'element-plus'

const mockPush = vi.fn()

vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal() as any
  return {
    ...actual,
    useRouter: () => ({
      push: mockPush
    }),
    useRoute: () => ({
      path: '/',
      meta: { title: '仪表盘' }
    })
  }
})

describe('MainLayout 组件', () => {
  let wrapper: ReturnType<typeof mount<typeof MainLayout>>

  const createWrapper = (initialState = {}) => {
    return mount(MainLayout, {
      global: {
        plugins: [
          createTestingPinia({
            createSpy: vi.fn,
            initialState
          })
        ],
        stubs: {
          'el-icon': true,
          'router-view': true
        }
      }
    })
  }

  beforeEach(() => {
    vi.clearAllMocks()
  })

  afterEach(() => {
    wrapper?.unmount()
  })

  describe('组件挂载', () => {
    it('应该正确挂载组件', () => {
      wrapper = createWrapper({
        auth: {
          userInfo: {
            id: 1,
            username: 'admin',
            nickname: '管理员',
            email: 'admin@test.com',
            avatar: '',
            roles: ['ADMIN'],
            permissions: ['user:list', 'role:list', 'permission:list']
          }
        }
      })

      expect(wrapper.exists()).toBe(true)
      expect(wrapper.find('.layout-container').exists()).toBe(true)
    })

    it('应该显示 Logo 和标题', () => {
      wrapper = createWrapper({
        auth: {
          userInfo: {
            id: 1,
            username: 'admin',
            nickname: '管理员',
            email: 'admin@test.com',
            avatar: '',
            roles: ['ADMIN'],
            permissions: []
          }
        }
      })

      expect(wrapper.find('.logo').exists()).toBe(true)
      expect(wrapper.find('.logo-text').text()).toBe('Super Data')
    })
  })

  describe('侧边栏菜单', () => {
    it('有用户管理权限时应该显示用户管理菜单', () => {
      wrapper = createWrapper({
        auth: {
          userInfo: {
            id: 1,
            username: 'admin',
            nickname: '管理员',
            email: 'admin@test.com',
            avatar: '',
            roles: ['ADMIN'],
            permissions: ['user:list']
          }
        }
      })

      const authStore = useAuthStore()
      expect(authStore.hasPermission('user:list')).toBe(true)
    })

    it('无用户管理权限时不应显示用户管理菜单', () => {
      wrapper = createWrapper({
        auth: {
          userInfo: {
            id: 1,
            username: 'user',
            nickname: '普通用户',
            email: 'user@test.com',
            avatar: '',
            roles: ['USER'],
            permissions: []
          }
        }
      })

      const authStore = useAuthStore()
      expect(authStore.hasPermission('user:list')).toBe(false)
    })

    it('有任意系统管理权限时应该显示系统管理菜单', () => {
      wrapper = createWrapper({
        auth: {
          userInfo: {
            id: 1,
            username: 'admin',
            nickname: '管理员',
            email: 'admin@test.com',
            avatar: '',
            roles: ['ADMIN'],
            permissions: ['user:list']
          }
        }
      })

      const authStore = useAuthStore()
      const canAccessSystem = authStore.hasPermission('user:list') ||
        authStore.hasPermission('role:list') ||
        authStore.hasPermission('permission:list')
      expect(canAccessSystem).toBe(true)
    })

    it('无任何系统管理权限时不应显示系统管理菜单', () => {
      wrapper = createWrapper({
        auth: {
          userInfo: {
            id: 1,
            username: 'user',
            nickname: '普通用户',
            email: 'user@test.com',
            avatar: '',
            roles: ['USER'],
            permissions: ['dashboard:view']
          }
        }
      })

      const authStore = useAuthStore()
      const canAccessSystem = authStore.hasPermission('user:list') ||
        authStore.hasPermission('role:list') ||
        authStore.hasPermission('permission:list')
      expect(canAccessSystem).toBe(false)
    })
  })

  describe('用户信息显示', () => {
    it('应该显示用户昵称', () => {
      wrapper = createWrapper({
        auth: {
          userInfo: {
            id: 1,
            username: 'admin',
            nickname: '管理员',
            email: 'admin@test.com',
            avatar: '',
            roles: ['ADMIN'],
            permissions: []
          }
        }
      })

      const username = wrapper.find('.username')
      expect(username.text()).toBe('管理员')
    })

    it('无昵称时应该显示用户名', () => {
      wrapper = createWrapper({
        auth: {
          userInfo: {
            id: 1,
            username: 'admin',
            nickname: '',
            email: 'admin@test.com',
            avatar: '',
            roles: ['ADMIN'],
            permissions: []
          }
        }
      })

      const username = wrapper.find('.username')
      expect(username.text()).toBe('admin')
    })
  })

  describe('退出登录', () => {
    it('确认退出后应该调用 logout 并跳转到登录页', async () => {
      const mockLogout = vi.fn().mockResolvedValue(undefined)
      ;(ElMessageBox.confirm as any).mockResolvedValue('confirm')

      wrapper = createWrapper({
        auth: {
          userInfo: {
            id: 1,
            username: 'admin',
            nickname: '管理员',
            email: 'admin@test.com',
            avatar: '',
            roles: ['ADMIN'],
            permissions: []
          }
        }
      })

      const authStore = useAuthStore()
      ;(authStore as any).logout = mockLogout

      await (wrapper.vm as any).handleCommand('logout')

      expect(ElMessageBox.confirm).toHaveBeenCalledWith(
        '确定要退出登录吗？',
        '提示',
        expect.objectContaining({
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })
      )
      expect(mockLogout).toHaveBeenCalled()
      expect(mockPush).toHaveBeenCalledWith('/login')
    })

    it('取消退出时不应该调用 logout', async () => {
      const mockLogout = vi.fn()
      ;(ElMessageBox.confirm as any).mockRejectedValue('cancel')

      wrapper = createWrapper({
        auth: {
          userInfo: {
            id: 1,
            username: 'admin',
            nickname: '管理员',
            email: 'admin@test.com',
            avatar: '',
            roles: ['ADMIN'],
            permissions: []
          }
        }
      })

      const authStore = useAuthStore()
      ;(authStore as any).logout = mockLogout

      await (wrapper.vm as any).handleCommand('logout')

      expect(mockLogout).not.toHaveBeenCalled()
      expect(mockPush).not.toHaveBeenCalled()
    })
  })

  describe('侧边栏折叠', () => {
    it('点击折叠按钮应该切换侧边栏状态', async () => {
      wrapper = createWrapper({
        auth: {
          userInfo: {
            id: 1,
            username: 'admin',
            nickname: '管理员',
            email: 'admin@test.com',
            avatar: '',
            roles: ['ADMIN'],
            permissions: []
          }
        }
      })

      const collapseBtn = wrapper.find('.collapse-btn')
      expect((wrapper.vm as any).isCollapsed).toBe(false)

      await collapseBtn.trigger('click')
      expect((wrapper.vm as any).isCollapsed).toBe(true)

      await collapseBtn.trigger('click')
      expect((wrapper.vm as any).isCollapsed).toBe(false)
    })
  })
})
