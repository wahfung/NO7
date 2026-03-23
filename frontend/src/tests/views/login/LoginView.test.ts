import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, VueWrapper } from '@vue/test-utils'
import { createTestingPinia } from '@pinia/testing'
import LoginView from '@/views/login/LoginView.vue'
import { useAuthStore } from '@/stores/auth'

// Mock Vue Router - 完整模拟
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
    }),
    createRouter: actual.createRouter,
    createWebHistory: actual.createWebHistory
  }
})

// Mock Element Plus
vi.mock('element-plus', () => ({
  ElMessage: {
    success: vi.fn(),
    error: vi.fn()
  },
  ElForm: { name: 'ElForm' },
  ElFormItem: { name: 'ElFormItem' },
  ElInput: { name: 'ElInput' },
  ElButton: { name: 'ElButton' },
  ElIcon: { name: 'ElIcon' }
}))

describe('LoginView', () => {
  let wrapper: VueWrapper<any>

  beforeEach(() => {
    vi.clearAllMocks()
    
    const pinia = createTestingPinia({
      stubActions: false
    })
    
    wrapper = mount(LoginView, {
      global: {
        plugins: [pinia],
        stubs: {
          'el-icon': true,
          'el-form': true,
          'el-form-item': true,
          'el-input': true,
          'el-button': true,
          'DataAnalysis': true,
          'User': true,
          'Lock': true
        }
      }
    })
  })

  it('组件正确挂载', () => {
    expect(wrapper.exists()).toBe(true)
    expect(wrapper.find('.login-container').exists()).toBe(true)
    expect(wrapper.find('.login-card').exists()).toBe(true)
  })

  it('初始表单数据为空', () => {
    const vm = wrapper.vm as any
    expect(vm.form.username).toBe('')
    expect(vm.form.password).toBe('')
  })

  it('loading 初始状态为 false', () => {
    const vm = wrapper.vm as any
    expect(vm.loading).toBe(false)
  })

  it('表单验证规则正确配置', () => {
    const vm = wrapper.vm as any
    expect(vm.rules.username).toBeDefined()
    expect(vm.rules.password).toBeDefined()
    expect(vm.rules.username[0].required).toBe(true)
    expect(vm.rules.password[0].required).toBe(true)
  })

  it('handleLogin 验证不通过时不调用登录', async () => {
    const authStore = useAuthStore()
    const loginSpy = vi.spyOn(authStore, 'login')
    
    const vm = wrapper.vm as any
    vm.formRef = {
      validate: vi.fn().mockResolvedValue(false)
    }
    
    await vm.handleLogin()
    
    expect(loginSpy).not.toHaveBeenCalled()
    expect(vm.loading).toBe(false)
  })

  it('handleLogin 验证通过时调用 authStore.login', async () => {
    const authStore = useAuthStore()
    const loginSpy = vi.spyOn(authStore, 'login').mockResolvedValue({})
    
    const vm = wrapper.vm as any
    vm.formRef = {
      validate: vi.fn().mockResolvedValue(true)
    }
    vm.form.username = 'admin'
    vm.form.password = '123456'
    
    await vm.handleLogin()
    
    expect(loginSpy).toHaveBeenCalledWith({ username: 'admin', password: '123456' })
    expect(vm.loading).toBe(false)
  })
})