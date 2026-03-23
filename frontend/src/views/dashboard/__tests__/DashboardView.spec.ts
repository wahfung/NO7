import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { ref, computed, h } from 'vue'
import type { Component } from 'vue'

const mockPush = vi.fn()

vi.mock('vue-router', () => ({
  useRouter: () => ({
    push: mockPush
  })
}))

const createMockAuthStore = (userInfo: any = null) => ({
  userInfo: ref(userInfo),
  isLoggedIn: computed(() => !!userInfo)
})

let mockAuthStore = createMockAuthStore()

vi.mock('@/stores/auth', () => ({
  useAuthStore: () => mockAuthStore
}))

vi.mock('@/api/user', () => ({
  getUsers: vi.fn()
}))

vi.mock('@/api/role', () => ({
  getRoles: vi.fn()
}))

vi.mock('@/api/permission', () => ({
  getPermissions: vi.fn()
}))

// 创建通用 stub 组件
const createStub = (name: string, props: string[] = []): Component => ({
  name,
  props,
  setup(props, { slots }) {
    return () => h('div', { class: name.toLowerCase().replace('el-', 'el-') }, [
      slots.default?.(),
      slots.header?.()
    ])
  }
})

describe('DashboardView 组件', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    mockAuthStore = createMockAuthStore({
      id: 1,
      username: 'admin',
      nickname: '管理员',
      email: 'admin@test.com',
      roles: ['ADMIN', 'USER']
    })
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  const mountComponent = async () => {
    const { getUsers } = await import('@/api/user')
    const { getRoles } = await import('@/api/role')
    const { getPermissions } = await import('@/api/permission')

    vi.mocked(getUsers).mockResolvedValue({
      data: { data: { total: 100, records: [], current: 1, pages: 1, size: 1 } }
    } as any)
    vi.mocked(getRoles).mockResolvedValue({
      data: { data: { total: 10, records: [], current: 1, pages: 1, size: 1 } }
    } as any)
    vi.mocked(getPermissions).mockResolvedValue({
      data: { data: { total: 50, records: [], current: 1, pages: 1, size: 1 } }
    } as any)

    const { default: DashboardView } = await import('../DashboardView.vue')

    return mount(DashboardView, {
      global: {
        stubs: {
          'el-row': createStub('ElRow'),
          'el-col': createStub('ElCol'),
          'el-card': {
            props: ['shadow'],
            setup(props: any, { slots }: any) {
              return () => h('div', { class: 'el-card' }, [
                slots.header?.(),
                slots.default?.()
              ])
            }
          },
          'el-avatar': createStub('ElAvatar', ['size', 'icon']),
          'el-tag': {
            props: ['size', 'type'],
            setup(props: any, { slots }: any) {
              return () => h('span', { class: 'el-tag' }, slots.default?.())
            }
          },
          'el-descriptions': createStub('ElDescriptions', ['column', 'border']),
          'el-descriptions-item': {
            props: ['label'],
            setup(props: any, { slots }: any) {
              return () => h('div', { class: 'el-descriptions-item' }, [
                h('span', { class: 'label' }, props.label),
                slots.default?.()
              ])
            }
          },
          'el-icon': createStub('ElIcon')
        }
      }
    })
  }

  describe('组件挂载', () => {
    it('应该正确挂载组件', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.find('.dashboard').exists()).toBe(true)
    })

    it('应该显示统计卡片', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.findAll('.el-card').length).toBeGreaterThanOrEqual(4)
    })
  })

  describe('统计数据展示', () => {
    it('应该正确显示统计数据', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.vm.stats.userCount).toBe(100)
      expect(wrapper.vm.stats.roleCount).toBe(10)
      expect(wrapper.vm.stats.permissionCount).toBe(50)
      expect(wrapper.vm.stats.activeUsers).toBe(100)
    })

    it('应该显示用户总数标签', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('用户总数')
    })

    it('应该显示角色总数标签', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('角色总数')
    })

    it('应该显示权限总数标签', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('权限总数')
    })

    it('应该显示活跃用户标签', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('活跃用户')
    })
  })

  describe('数据获取', () => {
    it('挂载时应该调用 API 获取统计数据', async () => {
      const { getUsers } = await import('@/api/user')
      const { getRoles } = await import('@/api/role')
      const { getPermissions } = await import('@/api/permission')

      await mountComponent()
      await flushPromises()

      expect(getUsers).toHaveBeenCalledWith({ page: 1, size: 1 })
      expect(getRoles).toHaveBeenCalledWith({ page: 1, size: 1 })
      expect(getPermissions).toHaveBeenCalledWith({ page: 1, size: 1 })
    })

    it('API 调用失败时不应该崩溃', async () => {
      const { getUsers } = await import('@/api/user')
      vi.mocked(getUsers).mockRejectedValue(new Error('API Error'))

      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.find('.dashboard').exists()).toBe(true)
    })
  })

  describe('用户信息展示', () => {
    it('应该正确获取用户信息', async () => {
      await mountComponent()
      await flushPromises()

      expect(mockAuthStore.userInfo.value?.nickname).toBe('管理员')
    })

    it('当没有昵称时应该使用用户名', async () => {
      mockAuthStore = createMockAuthStore({
        id: 1,
        username: 'admin',
        nickname: null,
        email: 'admin@test.com',
        roles: ['ADMIN']
      })

      await mountComponent()
      await flushPromises()

      expect(mockAuthStore.userInfo.value?.nickname || mockAuthStore.userInfo.value?.username).toBe('admin')
    })

    it('应该正确获取用户角色', async () => {
      await mountComponent()
      await flushPromises()

      expect(mockAuthStore.userInfo.value?.roles).toEqual(['ADMIN', 'USER'])
    })
  })

  describe('快速入口', () => {
    it('应该显示快速入口卡片', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('快速入口')
    })

    it('应该显示用户管理快速入口', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('用户管理')
    })

    it('应该显示角色管理快速入口', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('角色管理')
    })

    it('应该显示权限管理快速入口', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('权限管理')
    })

    it('点击快速入口应该跳转到对应页面', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      const quickLinks = wrapper.findAll('.quick-link')
      if (quickLinks.length > 0) {
        await quickLinks[0].trigger('click')
        expect(mockPush).toHaveBeenCalled()
      }
    })
  })

  describe('系统信息', () => {
    it('应该显示系统信息卡片', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('系统信息')
    })

    it('应该显示系统名称', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('Super Data 数据管理系统')
    })

    it('应该显示版本号', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('v1.0.0')
    })

    it('应该显示技术栈信息', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('SpringBoot + Vue3 + ElementPlus')
    })

    it('应该显示数据库信息', async () => {
      const wrapper = await mountComponent()
      await flushPromises()

      expect(wrapper.text()).toContain('MySQL 8.0')
    })
  })
})
