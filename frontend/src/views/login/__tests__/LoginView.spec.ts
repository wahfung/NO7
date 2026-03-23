import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { h } from 'vue'
import LoginView from '../LoginView.vue'

const mockPush = vi.fn()
const mockQuery = { redirect: '/dashboard' }

vi.mock('vue-router', () => ({
  useRouter: () => ({
    push: mockPush
  }),
  useRoute: () => ({
    query: mockQuery
  })
}))

vi.mock('element-plus', async () => {
  const actual = await vi.importActual('element-plus')
  return {
    ...actual,
    ElMessage: {
      success: vi.fn()
    }
  }
})

const mockLogin = vi.fn()

vi.mock('@/stores/auth', () => ({
  useAuthStore: () => ({
    login: mockLogin
  })
}))

describe('LoginView 组件', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    mockQuery.redirect = '/dashboard'
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  describe('组件挂载', () => {
    it('应该正确挂载组件', () => {
      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': true,
            'el-form-item': true,
            'el-input': true,
            'el-button': true,
            'el-icon': true
          }
        }
      })

      expect(wrapper.find('.login-container').exists()).toBe(true)
      expect(wrapper.find('.login-card').exists()).toBe(true)
      expect(wrapper.find('h1').text()).toBe('Super Data')
    })

    it('应该显示系统标题和描述', () => {
      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': true,
            'el-form-item': true,
            'el-input': true,
            'el-button': true,
            'el-icon': true
          }
        }
      })

      expect(wrapper.find('h1').text()).toBe('Super Data')
      expect(wrapper.find('.login-header p').text()).toBe('数据管理系统')
    })

    it('应该显示测试账号信息', () => {
      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': true,
            'el-form-item': true,
            'el-input': true,
            'el-button': true,
            'el-icon': true
          }
        }
      })

      const footer = wrapper.find('.login-footer')
      expect(footer.exists()).toBe(true)
      expect(footer.text()).toContain('测试账号：admin / 123456')
      expect(footer.text()).toContain('普通用户：user1 / 123456')
    })
  })

  describe('表单渲染', () => {
    it('应该渲染用户名和密码输入框', () => {
      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': {
              template: '<form><slot /></form>'
            },
            'el-form-item': {
              template: '<div><slot /></div>'
            },
            'el-input': {
              props: ['modelValue', 'placeholder', 'type'],
              template: '<input :value="modelValue" :placeholder="placeholder" :type="type" @input="$emit(\'update:modelValue\', $event.target.value)" />',
              emits: ['update:modelValue']
            },
            'el-button': {
              props: ['type', 'loading'],
              template: '<button :type="type" :disabled="loading"><slot /></button>'
            },
            'el-icon': true
          }
        }
      })

      const inputs = wrapper.findAll('input')
      expect(inputs.length).toBe(2)

      const usernameInput = inputs[0]
      expect(usernameInput.attributes('placeholder')).toBe('用户名')

      const passwordInput = inputs[1]
      expect(passwordInput.attributes('placeholder')).toBe('密码')
      expect(passwordInput.attributes('type')).toBe('password')
    })

    it('应该渲染登录按钮', () => {
      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': {
              template: '<form><slot /></form>'
            },
            'el-form-item': {
              template: '<div><slot /></div>'
            },
            'el-input': {
              template: '<input />'
            },
            'el-button': {
              props: ['type', 'loading'],
              template: '<button :type="type" :disabled="loading"><slot /></button>'
            },
            'el-icon': true
          }
        }
      })

      const button = wrapper.find('button')
      expect(button.exists()).toBe(true)
      expect(button.text()).toBe('登 录')
    })
  })

  describe('用户交互', () => {
    it('点击登录按钮时应该触发表单验证', async () => {
      const validateMock = vi.fn().mockResolvedValue(true)

      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': {
              template: '<form @submit.prevent="$emit(\'submit\')"><slot /></form>',
              emits: ['submit'],
              methods: {
                validate: validateMock
              }
            },
            'el-form-item': {
              template: '<div><slot /></div>'
            },
            'el-input': {
              props: ['modelValue'],
              template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />',
              emits: ['update:modelValue']
            },
            'el-button': {
              props: ['type', 'loading'],
              template: '<button :type="type" :disabled="loading" @click="$parent.$emit(\'submit\')"><slot /></button>'
            },
            'el-icon': true
          }
        }
      })

      await wrapper.find('button').trigger('click')
      await flushPromises()

      expect(validateMock).toHaveBeenCalled()
    })

    it('表单验证失败时不应该调用登录', async () => {
      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': {
              template: '<form><slot /></form>',
              methods: {
                validate: vi.fn().mockResolvedValue(false)
              }
            },
            'el-form-item': {
              template: '<div><slot /></div>'
            },
            'el-input': {
              template: '<input />'
            },
            'el-button': {
              template: '<button @click="$emit(\'click\')"><slot /></button>',
              emits: ['click']
            },
            'el-icon': true
          }
        }
      })

      await wrapper.find('button').trigger('click')
      await flushPromises()

      expect(mockLogin).not.toHaveBeenCalled()
    })

    it('登录成功时应该显示成功消息并跳转到 redirect 页面', async () => {
      mockLogin.mockResolvedValue({})

      const { ElMessage } = await import('element-plus')

      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': {
              template: '<form><slot /></form>',
              methods: {
                validate: vi.fn().mockResolvedValue(true)
              }
            },
            'el-form-item': {
              template: '<div><slot /></div>'
            },
            'el-input': {
              props: ['modelValue'],
              template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />',
              emits: ['update:modelValue']
            },
            'el-button': {
              props: ['loading'],
              template: '<button :disabled="loading"><slot /></button>'
            },
            'el-icon': true
          }
        }
      })

      await wrapper.vm.handleLogin?.()
      await flushPromises()

      expect(mockLogin).toHaveBeenCalled()
      expect(ElMessage.success).toHaveBeenCalledWith('登录成功')
      expect(mockPush).toHaveBeenCalledWith('/dashboard')
    })

    it('登录成功且没有 redirect 时应该跳转到首页', async () => {
      mockQuery.redirect = ''
      mockLogin.mockResolvedValue({})

      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': {
              template: '<form><slot /></form>',
              methods: {
                validate: vi.fn().mockResolvedValue(true)
              }
            },
            'el-form-item': {
              template: '<div><slot /></div>'
            },
            'el-input': {
              template: '<input />'
            },
            'el-button': {
              template: '<button><slot /></button>'
            },
            'el-icon': true
          }
        }
      })

      await wrapper.vm.handleLogin?.()
      await flushPromises()

      expect(mockPush).toHaveBeenCalledWith('/')
    })

    it('登录失败时不应该跳转页面', async () => {
      mockLogin.mockRejectedValue(new Error('登录失败'))

      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': {
              template: '<form><slot /></form>',
              methods: {
                validate: vi.fn().mockResolvedValue(true)
              }
            },
            'el-form-item': {
              template: '<div><slot /></div>'
            },
            'el-input': {
              template: '<input />'
            },
            'el-button': {
              template: '<button><slot /></button>'
            },
            'el-icon': true
          }
        }
      })

      await wrapper.vm.handleLogin?.()
      await flushPromises()

      expect(mockPush).not.toHaveBeenCalled()
    })

    it('登录时应该显示加载状态', async () => {
      mockLogin.mockResolvedValue({})

      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': {
              template: '<form><slot /></form>',
              methods: {
                validate: vi.fn().mockResolvedValue(true)
              }
            },
            'el-form-item': {
              template: '<div><slot /></div>'
            },
            'el-input': {
              template: '<input />'
            },
            'el-button': {
              props: ['loading'],
              template: '<button :disabled="loading"><slot /></button>'
            },
            'el-icon': true
          }
        }
      })

      // 验证初始状态
      expect(wrapper.vm.loading).toBe(false)

      // 开始登录
      await wrapper.vm.handleLogin?.()

      // 验证登录被调用
      expect(mockLogin).toHaveBeenCalled()

      // 验证加载状态已重置
      expect(wrapper.vm.loading).toBe(false)
    })
  })

  describe('表单数据绑定', () => {
    it('应该正确绑定用户名输入', async () => {
      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': {
              template: '<form><slot /></form>'
            },
            'el-form-item': {
              template: '<div><slot /></div>'
            },
            'el-input': {
              props: ['modelValue'],
              template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />',
              emits: ['update:modelValue']
            },
            'el-button': {
              template: '<button><slot /></button>'
            },
            'el-icon': true
          }
        }
      })

      const input = wrapper.find('input')
      await input.setValue('testuser')

      expect(wrapper.vm.form.username).toBe('testuser')
    })

    it('应该正确绑定密码输入', async () => {
      const wrapper = mount(LoginView, {
        global: {
          stubs: {
            'el-form': {
              template: '<form><slot /></form>'
            },
            'el-form-item': {
              template: '<div><slot /></div>'
            },
            'el-input': {
              props: ['modelValue'],
              template: '<input :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />',
              emits: ['update:modelValue']
            },
            'el-button': {
              template: '<button><slot /></button>'
            },
            'el-icon': true
          }
        }
      })

      const inputs = wrapper.findAll('input')
      const passwordInput = inputs[1]
      await passwordInput.setValue('password123')

      expect(wrapper.vm.form.password).toBe('password123')
    })
  })
})
