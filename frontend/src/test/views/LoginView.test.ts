import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createTestingPinia } from '@pinia/testing'
import LoginView from '@/views/login/LoginView.vue'
import { useAuthStore } from '@/stores/auth'
import { ElMessage } from 'element-plus'

const mockPush = vi.fn()

vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal() as any
  return {
    ...actual,
    useRouter: () => ({
      push: mockPush
    }),
    useRoute: () => ({
      query: {}
    })
  }
})

describe('LoginView 组件', () => {
  let wrapper: ReturnType<typeof mount<typeof LoginView>>

  const createWrapper = (initialState = {}) => {
    return mount(LoginView, {
      global: {
        plugins: [
          createTestingPinia({
            createSpy: vi.fn,
            initialState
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
    it('应该正确挂载组件', () => {
      wrapper = createWrapper()

      expect(wrapper.exists()).toBe(true)
      expect(wrapper.find('.login-container').exists()).toBe(true)
      expect(wrapper.find('.login-card').exists()).toBe(true)
    })

    it('应该显示登录表单', () => {
      wrapper = createWrapper()

      expect(wrapper.find('.login-form').exists()).toBe(true)
      expect(wrapper.find('.login-btn').exists()).toBe(true)
    })

    it('应该显示系统标题', () => {
      wrapper = createWrapper()

      expect(wrapper.find('.login-header h1').text()).toBe('Super Data')
      expect(wrapper.find('.login-header p').text()).toBe('数据管理系统')
    })

    it('应该显示测试账号信息', () => {
      wrapper = createWrapper()

      expect(wrapper.find('.login-footer').text()).toContain('admin / 123456')
      expect(wrapper.find('.login-footer').text()).toContain('user1 / 123456')
    })
  })

  describe('表单验证', () => {
    it('用户名和密码为空时应该有验证规则', () => {
      wrapper = createWrapper()

      const rules = (wrapper.vm as any).rules
      expect(rules.username).toBeDefined()
      expect(rules.password).toBeDefined()
      expect(rules.username[0].required).toBe(true)
      expect(rules.password[0].required).toBe(true)
    })

    it('表单初始状态应该为空', () => {
      wrapper = createWrapper()

      const form = (wrapper.vm as any).form
      expect(form.username).toBe('')
      expect(form.password).toBe('')
    })
  })

  describe('登录功能', () => {
    it('登录成功后应该跳转到首页', async () => {
      const mockLogin = vi.fn().mockResolvedValue(undefined)

      wrapper = createWrapper()

      const authStore = useAuthStore()
      ;(authStore as any).login = mockLogin

      ;(wrapper.vm as any).form.username = 'admin'
      ;(wrapper.vm as any).form.password = '123456'

      const mockValidate = vi.fn().mockResolvedValue(true)
      ;(wrapper.vm as any).formRef = { validate: mockValidate }

      await (wrapper.vm as any).handleLogin()

      expect(mockLogin).toHaveBeenCalledWith({
        username: 'admin',
        password: '123456'
      })
      expect(ElMessage.success).toHaveBeenCalledWith('登录成功')
      expect(mockPush).toHaveBeenCalledWith('/')
    })

    it('有重定向参数时应该跳转到指定页面', async () => {
      vi.mock('vue-router', async (importOriginal) => {
        const actual = await importOriginal() as any
        return {
          ...actual,
          useRouter: () => ({
            push: mockPush
          }),
          useRoute: () => ({
            query: { redirect: '/dashboard' }
          })
        }
      })

      const mockLogin = vi.fn().mockResolvedValue(undefined)

      wrapper = createWrapper()

      const authStore = useAuthStore()
      ;(authStore as any).login = mockLogin

      ;(wrapper.vm as any).form.username = 'admin'
      ;(wrapper.vm as any).form.password = '123456'

      const mockValidate = vi.fn().mockResolvedValue(true)
      ;(wrapper.vm as any).formRef = { validate: mockValidate }

      await (wrapper.vm as any).handleLogin()

      expect(mockPush).toHaveBeenCalledWith('/dashboard')
    })

    it('登录失败时应该处理错误', async () => {
      const mockLogin = vi.fn().mockRejectedValue(new Error('用户名或密码错误'))

      wrapper = createWrapper()

      const authStore = useAuthStore()
      ;(authStore as any).login = mockLogin

      ;(wrapper.vm as any).form.username = 'admin'
      ;(wrapper.vm as any).form.password = 'wrong'

      const mockValidate = vi.fn().mockResolvedValue(true)
      ;(wrapper.vm as any).formRef = { validate: mockValidate }

      await (wrapper.vm as any).handleLogin()

      expect(mockLogin).toHaveBeenCalled()
      expect(mockPush).not.toHaveBeenCalled()
    })

    it('表单验证失败时不应调用登录 API', async () => {
      const mockLogin = vi.fn()

      wrapper = createWrapper()

      const authStore = useAuthStore()
      ;(authStore as any).login = mockLogin

      const mockValidate = vi.fn().mockResolvedValue(false)
      ;(wrapper.vm as any).formRef = { validate: mockValidate }

      await (wrapper.vm as any).handleLogin()

      expect(mockLogin).not.toHaveBeenCalled()
    })
  })

  describe('加载状态', () => {
    it('初始时加载状态应该为 false', () => {
      wrapper = createWrapper()

      expect((wrapper.vm as any).loading).toBe(false)
    })

    it('登录过程中应该显示加载状态', async () => {
      let resolveLogin: () => void
      const mockLogin = vi.fn().mockImplementation(() => new Promise<void>(resolve => {
        resolveLogin = resolve
      }))

      wrapper = createWrapper()

      const authStore = useAuthStore()
      ;(authStore as any).login = mockLogin

      ;(wrapper.vm as any).form.username = 'admin'
      ;(wrapper.vm as any).form.password = '123456'

      const mockValidate = vi.fn().mockResolvedValue(true)
      ;(wrapper.vm as any).formRef = { validate: mockValidate }

      const loginPromise = (wrapper.vm as any).handleLogin()

      expect((wrapper.vm as any).loading).toBe(true)

      resolveLogin!()
      await loginPromise

      expect((wrapper.vm as any).loading).toBe(false)
    })
  })
})
