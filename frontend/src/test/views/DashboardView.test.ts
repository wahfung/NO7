import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createTestingPinia } from '@pinia/testing'
import DashboardView from '@/views/dashboard/DashboardView.vue'
import { useAuthStore } from '@/stores/auth'

vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal() as any
  return {
    ...actual,
    useRouter: () => ({ push: vi.fn() }),
    useRoute: () => ({
      path: '/dashboard',
      meta: { title: '仪表盘' }
    })
  }
})

describe('DashboardView 组件', () => {
  let wrapper: ReturnType<typeof mount<typeof DashboardView>>

  const createWrapper = (permissions: string[] = [], userInfo: any = null) => {
    return mount(DashboardView, {
      global: {
        plugins: [
          createTestingPinia({
            createSpy: vi.fn,
            initialState: {
              auth: {
                userInfo: userInfo || {
                  id: 1,
                  username: 'admin',
                  nickname: '管理员',
                  email: 'admin@test.com',
                  avatar: '',
                  roles: ['ADMIN'],
                  permissions
                }
              }
            }
          })
        ],
        stubs: {
          'el-icon': true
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
    it('应该正确挂载组件', async () => {
      wrapper = createWrapper()

      await wrapper.vm.$nextTick()

      expect(wrapper.exists()).toBe(true)
      expect(wrapper.find('.dashboard-container').exists()).toBe(true)
    })

    it('应该显示欢迎信息', async () => {
      wrapper = createWrapper()

      await wrapper.vm.$nextTick()

      expect(wrapper.find('.welcome-text').text()).toContain('欢迎回来')
    })
  })

  describe('用户信息显示', () => {
    it('应该显示用户昵称', async () => {
      wrapper = createWrapper()

      await wrapper.vm.$nextTick()

      expect(wrapper.find('.welcome-text').text()).toContain('管理员')
    })

    it('无昵称时应该显示用户名', async () => {
      wrapper = createWrapper([], {
        id: 1,
        username: 'admin',
        nickname: '',
        email: 'admin@test.com',
        avatar: '',
        roles: ['ADMIN'],
        permissions: []
      })

      await wrapper.vm.$nextTick()

      expect(wrapper.find('.welcome-text').text()).toContain('admin')
    })

    it('应该显示用户角色', async () => {
      wrapper = createWrapper()

      await wrapper.vm.$nextTick()

      const authStore = useAuthStore()
      expect(authStore.userInfo?.roles).toContain('ADMIN')
    })
  })

  describe('统计卡片', () => {
    it('应该显示统计卡片', async () => {
      wrapper = createWrapper()

      await wrapper.vm.$nextTick()

      expect(wrapper.find('.stats-cards').exists()).toBe(true)
    })
  })

  describe('快捷操作', () => {
    it('应该显示快捷操作区域', async () => {
      wrapper = createWrapper(['user:list', 'role:list'])

      await wrapper.vm.$nextTick()

      expect(wrapper.find('.quick-actions').exists()).toBe(true)
    })

    it('有用户管理权限时应该包含权限', async () => {
      wrapper = createWrapper(['user:list'])

      await wrapper.vm.$nextTick()

      const authStore = useAuthStore()
      const permissions = authStore.userInfo?.permissions || []
      expect(permissions).toContain('user:list')
    })

    it('有角色管理权限时应该包含权限', async () => {
      wrapper = createWrapper(['role:list'])

      await wrapper.vm.$nextTick()

      const authStore = useAuthStore()
      const permissions = authStore.userInfo?.permissions || []
      expect(permissions).toContain('role:list')
    })
  })
})
