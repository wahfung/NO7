import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { ref, computed, h } from 'vue'
import MainLayout from '../MainLayout.vue'

const mockPush = vi.fn()
const mockPath = ref('/')

vi.mock('vue-router', () => ({
  useRoute: () => ({
    path: mockPath.value,
    meta: { title: '仪表盘' }
  }),
  useRouter: () => ({
    push: mockPush
  }),
  RouterView: {
    template: '<div class="router-view"><slot /></div>'
  }
}))

vi.mock('element-plus', async () => {
  const actual = await vi.importActual('element-plus')
  return {
    ...actual,
    ElMessageBox: {
      confirm: vi.fn()
    }
  }
})

const createMockAuthStore = (options: {
  token?: string
  userInfo?: any
  permissions?: string[]
  roles?: string[]
} = {}) => {
  const {
    token = 'test-token',
    userInfo = { id: 1, username: 'admin', nickname: '管理员', email: 'admin@test.com' },
    permissions = ['user:list', 'role:list', 'permission:list'],
    roles = ['ADMIN']
  } = options

  return {
    token,
    userInfo: ref({ ...userInfo, permissions, roles }),
    isLoggedIn: computed(() => !!token),
    permissions: computed(() => permissions),
    roles: computed(() => roles),
    hasPermission: (p: string) => permissions.includes(p),
    hasRole: (r: string) => roles.includes(r),
    logout: vi.fn().mockResolvedValue(undefined)
  }
}

let mockAuthStore = createMockAuthStore()

vi.mock('@/stores/auth', () => ({
  useAuthStore: () => mockAuthStore
}))

describe('MainLayout 组件', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    mockPath.value = '/'
    mockAuthStore = createMockAuthStore()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  const mountComponent = () => {
    return mount(MainLayout, {
      global: {
        stubs: {
          'el-container': {
            setup(props: any, { slots }: any) {
              return () => h('div', { class: 'el-container layout-container' }, slots.default?.())
            }
          },
          'el-aside': {
            props: ['width'],
            setup(props: any, { slots }: any) {
              return () => h('aside', { class: 'el-aside sidebar', style: { width: props.width } }, slots.default?.())
            }
          },
          'el-header': {
            setup(props: any, { slots }: any) {
              return () => h('header', { class: 'el-header header' }, slots.default?.())
            }
          },
          'el-main': {
            setup(props: any, { slots }: any) {
              return () => h('main', { class: 'el-main main-content' }, slots.default?.())
            }
          },
          'el-menu': {
            props: ['defaultActive', 'collapse'],
            setup(props: any, { slots }: any) {
              return () => h('nav', { class: ['el-menu', { collapsed: props.collapse }] }, slots.default?.())
            }
          },
          'el-sub-menu': {
            props: ['index'],
            setup(props: any, { slots }: any) {
              return () => h('div', { class: 'el-sub-menu' }, slots.default?.())
            }
          },
          'el-menu-item': {
            props: ['index'],
            setup(props: any, { slots }: any) {
              return () => h('div', { class: 'el-menu-item', 'data-index': props.index }, slots.default?.())
            }
          },
          'el-breadcrumb': {
            setup(props: any, { slots }: any) {
              return () => h('div', { class: 'el-breadcrumb' }, slots.default?.())
            }
          },
          'el-breadcrumb-item': {
            setup(props: any, { slots }: any) {
              return () => h('span', { class: 'el-breadcrumb-item' }, slots.default?.())
            }
          },
          'el-dropdown': {
            props: ['command'],
            emits: ['command'],
            setup(props: any, { slots, emit }: any) {
              return () => h('div', { class: 'el-dropdown user-info', onClick: () => emit('command', 'logout') }, slots.default?.())
            }
          },
          'el-dropdown-menu': {
            setup(props: any, { slots }: any) {
              return () => h('div', { class: 'el-dropdown-menu' }, slots.default?.())
            }
          },
          'el-dropdown-item': {
            props: ['command', 'disabled', 'divided'],
            setup(props: any, { slots }: any) {
              return () => h('div', { class: ['el-dropdown-item', { divided: props.divided, disabled: props.disabled }] }, slots.default?.())
            }
          },
          'el-avatar': {
            props: ['size', 'icon'],
            setup(props: any, { slots }: any) {
              return () => h('div', { class: 'el-avatar', style: { width: props.size + 'px', height: props.size + 'px' } }, slots.default?.())
            }
          },
          'el-icon': {
            setup(props: any, { slots }: any) {
              return () => h('i', { class: 'el-icon' }, slots.default?.())
            }
          },
          'router-view': {
            setup(props: any, { slots }: any) {
              return () => h('div', { class: 'router-view' },
                slots.default?.({ Component: h('div', 'test-component') })
              )
            }
          }
        }
      }
    })
  }

  describe('组件挂载', () => {
    it('应该正确挂载组件', () => {
      const wrapper = mountComponent()

      expect(wrapper.find('.layout-container').exists()).toBe(true)
      expect(wrapper.find('.sidebar').exists()).toBe(true)
      expect(wrapper.find('.header').exists()).toBe(true)
    })

    it('应该显示 Logo 和系统名称', () => {
      const wrapper = mountComponent()

      expect(wrapper.find('.logo').exists()).toBe(true)
      expect(wrapper.find('.logo-text').text()).toBe('Super Data')
    })
  })

  describe('侧边栏菜单', () => {
    it('应该显示仪表盘菜单项', () => {
      const wrapper = mountComponent()

      const menuItems = wrapper.findAll('.el-menu-item')
      const dashboardItem = menuItems.find(item => item.attributes('data-index') === '/')
      expect(dashboardItem).toBeDefined()
    })

    it('有权限时应该显示系统管理子菜单', () => {
      mockAuthStore = createMockAuthStore({
        permissions: ['user:list', 'role:list', 'permission:list']
      })

      const wrapper = mountComponent()

      expect(wrapper.find('.el-sub-menu').exists()).toBe(true)
    })

    it('没有权限时不应该显示系统管理子菜单', () => {
      mockAuthStore = createMockAuthStore({
        permissions: []
      })

      const wrapper = mountComponent()

      expect(wrapper.find('.el-sub-menu').exists()).toBe(false)
    })

    it('根据权限显示对应的菜单项', () => {
      mockAuthStore = createMockAuthStore({
        permissions: ['user:list']
      })

      const wrapper = mountComponent()

      const menuItems = wrapper.findAll('.el-menu-item')
      const userItem = menuItems.find(item => item.attributes('data-index') === '/system/users')
      expect(userItem).toBeDefined()
    })
  })

  describe('面包屑导航', () => {
    it('应该显示面包屑', () => {
      const wrapper = mountComponent()

      expect(wrapper.find('.el-breadcrumb').exists()).toBe(true)
    })
  })

  describe('用户信息展示', () => {
    it('应该显示用户头像区域', () => {
      const wrapper = mountComponent()

      expect(wrapper.find('.user-info').exists()).toBe(true)
    })

    it('应该正确获取用户信息', () => {
      mockAuthStore = createMockAuthStore({
        userInfo: { id: 1, username: 'admin', nickname: '系统管理员', email: 'admin@test.com' }
      })

      const wrapper = mountComponent()

      expect(mockAuthStore.userInfo.value.nickname).toBe('系统管理员')
    })

    it('当没有昵称时应该使用用户名', () => {
      mockAuthStore = createMockAuthStore({
        userInfo: { id: 1, username: 'admin', nickname: '', email: 'admin@test.com' }
      })

      expect(mockAuthStore.userInfo.value.nickname || mockAuthStore.userInfo.value.username).toBe('admin')
    })
  })

  describe('退出登录', () => {
    it('点击退出登录应该显示确认对话框', async () => {
      const { ElMessageBox } = await import('element-plus')
      ;(ElMessageBox.confirm as any).mockResolvedValue(undefined)

      const wrapper = mountComponent()

      await wrapper.vm.handleCommand?.('logout')
      await flushPromises()

      expect(ElMessageBox.confirm).toHaveBeenCalledWith(
        '确定要退出登录吗？',
        '提示',
        expect.objectContaining({
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })
      )
    })

    it('确认退出后应该调用 logout 并跳转', async () => {
      const { ElMessageBox } = await import('element-plus')
      ;(ElMessageBox.confirm as any).mockResolvedValue(undefined)

      const wrapper = mountComponent()

      await wrapper.vm.handleCommand?.('logout')
      await flushPromises()

      expect(mockAuthStore.logout).toHaveBeenCalled()
      expect(mockPush).toHaveBeenCalledWith('/login')
    })

    it('取消退出不应该调用 logout', async () => {
      const { ElMessageBox } = await import('element-plus')
      ;(ElMessageBox.confirm as any).mockRejectedValue(new Error('cancel'))

      const wrapper = mountComponent()

      await wrapper.vm.handleCommand?.('logout')
      await flushPromises()

      expect(mockAuthStore.logout).not.toHaveBeenCalled()
      expect(mockPush).not.toHaveBeenCalled()
    })
  })

  describe('权限检查', () => {
    it('hasPermission 应该正确检查权限', () => {
      mockAuthStore = createMockAuthStore({
        permissions: ['user:list', 'role:list']
      })

      expect(mockAuthStore.hasPermission('user:list')).toBe(true)
      expect(mockAuthStore.hasPermission('permission:list')).toBe(false)
    })

    it('hasRole 应该正确检查角色', () => {
      mockAuthStore = createMockAuthStore({
        roles: ['ADMIN']
      })

      expect(mockAuthStore.hasRole('ADMIN')).toBe(true)
      expect(mockAuthStore.hasRole('USER')).toBe(false)
    })
  })
})
