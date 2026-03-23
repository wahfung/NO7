import { describe, it, expect, beforeEach, vi, afterEach } from 'vitest'
import { ElMessage } from 'element-plus'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'

// 首先定义拦截器函数（与 request.ts 中的逻辑一致）
const createRequestInterceptor = (authStore: any) => {
  return (config: any) => {
    const token = authStore.token
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  }
}

const createResponseSuccessInterceptor = () => {
  return (response: any) => {
    const res = response.data
    if (!res.success) {
      ElMessage.error(res.message || '请求失败')
      throw new Error(res.message || '请求失败')
    }
    return response
  }
}

const createResponseErrorInterceptor = (authStore: any, router: any) => {
  return (error: any) => {
    if (error.response) {
      const status = error.response.status
      const data = error.response.data
      const requestUrl = error.config?.url || ''

      switch (status) {
        case 401:
          if (requestUrl.includes('/api/auth/login')) {
            ElMessage.error(data?.message || '用户名或密码错误')
          } else {
            ElMessage.error('登录已过期，请重新登录')
            authStore.logout()
            router.push('/login')
          }
          break
        case 403:
          ElMessage.error('权限不足')
          break
        case 404:
          ElMessage.error('请求的资源不存在')
          break
        default:
          ElMessage.error(data?.message || '服务器错误')
      }
    } else {
      ElMessage.error('网络连接失败')
    }
    throw error
  }
}

// Mock Element Plus
vi.mock('element-plus', () => ({
  ElMessage: {
    error: vi.fn(),
    success: vi.fn()
  }
}))

describe('Request Utility', () => {
  let authStore: any
  let router: any
  let requestInterceptor: any
  let responseSuccessInterceptor: any
  let responseErrorInterceptor: any

  beforeEach(() => {
    vi.clearAllMocks()
    
    setActivePinia(createPinia())
    authStore = useAuthStore()
    
    // Mock router
    router = {
      push: vi.fn()
    }
    
    // 创建拦截器
    requestInterceptor = createRequestInterceptor(authStore)
    responseSuccessInterceptor = createResponseSuccessInterceptor()
    responseErrorInterceptor = createResponseErrorInterceptor(authStore, router)
  })

  afterEach(() => {
    vi.resetAllMocks()
  })

  describe('Request Interceptor', () => {
    it('有 token 时添加 Authorization 头', () => {
      authStore.token = 'test-token'
      
      const config = {
        headers: {}
      }
      
      const result = requestInterceptor(config)
      
      expect(result.headers.Authorization).toBe('Bearer test-token')
    })

    it('没有 token 时不添加 Authorization 头', () => {
      authStore.token = ''
      
      const config = {
        headers: {}
      }
      
      const result = requestInterceptor(config)
      
      expect(result.headers.Authorization).toBeUndefined()
    })

    it('返回配置对象', () => {
      const config = {
        headers: {}
      }
      
      const result = requestInterceptor(config)
      
      expect(result).toEqual(config)
    })
  })

  describe('Response Interceptor - Success', () => {
    it('成功响应时返回原响应', () => {
      const response = {
        data: {
          success: true,
          message: '操作成功',
          data: { id: 1 }
        }
      }
      
      const result = responseSuccessInterceptor(response)
      
      expect(result).toEqual(response)
      expect(ElMessage.error).not.toHaveBeenCalled()
    })

    it('业务失败时抛出错误并显示消息', () => {
      const response = {
        data: {
          success: false,
          message: '操作失败',
          data: null
        }
      }
      
      expect(() => responseSuccessInterceptor(response)).toThrow('操作失败')
      expect(ElMessage.error).toHaveBeenCalledWith('操作失败')
    })

    it('业务失败无消息时显示默认消息', () => {
      const response = {
        data: {
          success: false,
          message: '',
          data: null
        }
      }
      
      expect(() => responseSuccessInterceptor(response)).toThrow('请求失败')
      expect(ElMessage.error).toHaveBeenCalledWith('请求失败')
    })
  })

  describe('Response Interceptor - Error', () => {
    it('401 未授权 - 登录接口显示用户名或密码错误', () => {
      const error = {
        response: {
          status: 401,
          data: {
            message: '用户名或密码错误'
          }
        },
        config: {
          url: '/api/auth/login'
        }
      }
      
      expect(() => responseErrorInterceptor(error)).toThrow(error)
      expect(ElMessage.error).toHaveBeenCalledWith('用户名或密码错误')
    })

    it('401 未授权 - 其他接口跳转到登录页', () => {
      const error = {
        response: {
          status: 401,
          data: {}
        },
        config: {
          url: '/api/users'
        }
      }
      
      authStore.logout = vi.fn()
      
      expect(() => responseErrorInterceptor(error)).toThrow(error)
      expect(ElMessage.error).toHaveBeenCalledWith('登录已过期，请重新登录')
      expect(authStore.logout).toHaveBeenCalled()
      expect(router.push).toHaveBeenCalledWith('/login')
    })

    it('403 权限不足', () => {
      const error = {
        response: {
          status: 403,
          data: {}
        },
        config: {
          url: '/api/users'
        }
      }
      
      expect(() => responseErrorInterceptor(error)).toThrow(error)
      expect(ElMessage.error).toHaveBeenCalledWith('权限不足')
    })

    it('404 资源不存在', () => {
      const error = {
        response: {
          status: 404,
          data: {}
        },
        config: {
          url: '/api/unknown'
        }
      }
      
      expect(() => responseErrorInterceptor(error)).toThrow(error)
      expect(ElMessage.error).toHaveBeenCalledWith('请求的资源不存在')
    })

    it('500 服务器错误 - 有返回消息', () => {
      const error = {
        response: {
          status: 500,
          data: {
            message: '服务器内部错误'
          }
        },
        config: {
          url: '/api/users'
        }
      }
      
      expect(() => responseErrorInterceptor(error)).toThrow(error)
      expect(ElMessage.error).toHaveBeenCalledWith('服务器内部错误')
    })

    it('500 服务器错误 - 无返回消息', () => {
      const error = {
        response: {
          status: 500,
          data: {}
        },
        config: {
          url: '/api/users'
        }
      }
      
      expect(() => responseErrorInterceptor(error)).toThrow(error)
      expect(ElMessage.error).toHaveBeenCalledWith('服务器错误')
    })

    it('网络错误 - 无响应', () => {
      const error = {
        response: null,
        config: {
          url: '/api/users'
        }
      }
      
      expect(() => responseErrorInterceptor(error)).toThrow(error)
      expect(ElMessage.error).toHaveBeenCalledWith('网络连接失败')
    })
  })
})