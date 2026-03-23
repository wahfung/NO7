import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import axios from 'axios'
import type { AxiosResponse, InternalAxiosRequestConfig } from 'axios'
import type { Result } from '@/types'

const mockElMessage = {
  error: vi.fn()
}

const mockRouter = {
  push: vi.fn()
}

const mockAuthStore = {
  token: '',
  logout: vi.fn()
}

vi.mock('element-plus', () => ({
  ElMessage: mockElMessage
}))

vi.mock('@/stores/auth', () => ({
  useAuthStore: () => mockAuthStore
}))

vi.mock('@/router', () => ({
  default: mockRouter
}))

describe('Request 工具', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mockAuthStore.token = ''
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  describe('请求拦截器', () => {
    it('当 token 存在时，应该在请求头中添加 Authorization', async () => {
      mockAuthStore.token = 'test-token'

      const { default: request } = await import('@/utils/request')

      const mockConfig: InternalAxiosRequestConfig = {
        headers: {} as any,
        url: '/api/test'
      } as InternalAxiosRequestConfig

      const fulfilled = (request.interceptors.request as any).handlers[0].fulfilled
      const result = fulfilled(mockConfig)

      expect(result.headers.Authorization).toBe('Bearer test-token')
    })

    it('当 token 为空时，不应该添加 Authorization 头', async () => {
      mockAuthStore.token = ''

      const { default: request } = await import('@/utils/request')

      const mockConfig: InternalAxiosRequestConfig = {
        headers: {} as any,
        url: '/api/test'
      } as InternalAxiosRequestConfig

      const fulfilled = (request.interceptors.request as any).handlers[0].fulfilled
      const result = fulfilled(mockConfig)

      expect(result.headers.Authorization).toBeUndefined()
    })

    it('请求拦截器错误处理应该返回 rejected Promise', async () => {
      const { default: request } = await import('@/utils/request')

      const error = new Error('Request Error')
      const rejected = (request.interceptors.request as any).handlers[0].rejected

      await expect(rejected(error)).rejects.toThrow('Request Error')
    })
  })

  describe('响应拦截器 - 成功响应', () => {
    it('当响应成功且 success 为 true 时，应该返回响应', async () => {
      const { default: request } = await import('@/utils/request')

      const mockResponse: AxiosResponse<Result<string>> = {
        data: {
          success: true,
          code: 200,
          message: 'success',
          data: 'test data'
        },
        status: 200,
        statusText: 'OK',
        headers: {},
        config: {} as any
      }

      const fulfilled = (request.interceptors.response as any).handlers[0].fulfilled
      const result = fulfilled(mockResponse)

      expect(result).toEqual(mockResponse)
      expect(mockElMessage.error).not.toHaveBeenCalled()
    })

    it('当响应 success 为 false 时，应该显示错误消息并 reject', async () => {
      const { default: request } = await import('@/utils/request')

      const mockResponse: AxiosResponse<Result<string>> = {
        data: {
          success: false,
          code: 400,
          message: '业务错误',
          data: null as any
        },
        status: 200,
        statusText: 'OK',
        headers: {},
        config: {} as any
      }

      const fulfilled = (request.interceptors.response as any).handlers[0].fulfilled

      await expect(fulfilled(mockResponse)).rejects.toThrow('业务错误')
      expect(mockElMessage.error).toHaveBeenCalledWith('业务错误')
    })

    it('当响应 message 为空时，应该显示默认错误消息', async () => {
      const { default: request } = await import('@/utils/request')

      const mockResponse: AxiosResponse<Result<string>> = {
        data: {
          success: false,
          code: 400,
          message: '',
          data: null as any
        },
        status: 200,
        statusText: 'OK',
        headers: {},
        config: {} as any
      }

      const fulfilled = (request.interceptors.response as any).handlers[0].fulfilled

      await expect(fulfilled(mockResponse)).rejects.toThrow('请求失败')
      expect(mockElMessage.error).toHaveBeenCalledWith('请求失败')
    })
  })

  describe('响应拦截器 - 错误响应', () => {
    it('401 状态码且为登录接口时，应该显示后端错误消息', async () => {
      const { default: request } = await import('@/utils/request')

      const error = {
        response: {
          status: 401,
          data: {
            success: false,
            message: '用户名或密码错误',
            code: 401,
            data: null
          }
        },
        config: {
          url: '/api/auth/login'
        }
      }

      const rejected = (request.interceptors.response as any).handlers[0].rejected

      await expect(rejected(error)).rejects.toEqual(error)
      expect(mockElMessage.error).toHaveBeenCalledWith('用户名或密码错误')
    })

    it('401 状态码且非登录接口时，应该显示登录过期并退出登录', async () => {
      mockAuthStore.token = 'expired-token'

      const { default: request } = await import('@/utils/request')

      const error = {
        response: {
          status: 401,
          data: {
            success: false,
            message: 'Token 过期',
            code: 401,
            data: null
          }
        },
        config: {
          url: '/api/users'
        }
      }

      const rejected = (request.interceptors.response as any).handlers[0].rejected

      await expect(rejected(error)).rejects.toEqual(error)
      expect(mockElMessage.error).toHaveBeenCalledWith('登录已过期，请重新登录')
      expect(mockAuthStore.logout).toHaveBeenCalled()
      expect(mockRouter.push).toHaveBeenCalledWith('/login')
    })

    it('403 状态码时，应该显示权限不足', async () => {
      const { default: request } = await import('@/utils/request')

      const error = {
        response: {
          status: 403,
          data: {
            success: false,
            message: 'Forbidden',
            code: 403,
            data: null
          }
        },
        config: {
          url: '/api/admin'
        }
      }

      const rejected = (request.interceptors.response as any).handlers[0].rejected

      await expect(rejected(error)).rejects.toEqual(error)
      expect(mockElMessage.error).toHaveBeenCalledWith('权限不足')
    })

    it('404 状态码时，应该显示资源不存在', async () => {
      const { default: request } = await import('@/utils/request')

      const error = {
        response: {
          status: 404,
          data: {
            success: false,
            message: 'Not Found',
            code: 404,
            data: null
          }
        },
        config: {
          url: '/api/not-exist'
        }
      }

      const rejected = (request.interceptors.response as any).handlers[0].rejected

      await expect(rejected(error)).rejects.toEqual(error)
      expect(mockElMessage.error).toHaveBeenCalledWith('请求的资源不存在')
    })

    it('500 状态码时，应该显示服务器错误', async () => {
      const { default: request } = await import('@/utils/request')

      const error = {
        response: {
          status: 500,
          data: {
            success: false,
            message: 'Internal Server Error',
            code: 500,
            data: null
          }
        },
        config: {
          url: '/api/error'
        }
      }

      const rejected = (request.interceptors.response as any).handlers[0].rejected

      await expect(rejected(error)).rejects.toEqual(error)
      expect(mockElMessage.error).toHaveBeenCalledWith('Internal Server Error')
    })

    it('无响应时，应该显示网络连接失败', async () => {
      const { default: request } = await import('@/utils/request')

      const error = {
        response: null,
        config: {
          url: '/api/test'
        }
      }

      const rejected = (request.interceptors.response as any).handlers[0].rejected

      await expect(rejected(error)).rejects.toEqual(error)
      expect(mockElMessage.error).toHaveBeenCalledWith('网络连接失败')
    })

    it('其他状态码应该显示后端返回的错误消息', async () => {
      const { default: request } = await import('@/utils/request')

      const error = {
        response: {
          status: 422,
          data: {
            success: false,
            message: '参数验证失败',
            code: 422,
            data: null
          }
        },
        config: {
          url: '/api/validate'
        }
      }

      const rejected = (request.interceptors.response as any).handlers[0].rejected

      await expect(rejected(error)).rejects.toEqual(error)
      expect(mockElMessage.error).toHaveBeenCalledWith('参数验证失败')
    })

    it('其他状态码且 message 为空时，应该显示默认服务器错误', async () => {
      const { default: request } = await import('@/utils/request')

      const error = {
        response: {
          status: 422,
          data: {
            success: false,
            message: '',
            code: 422,
            data: null
          }
        },
        config: {
          url: '/api/validate'
        }
      }

      const rejected = (request.interceptors.response as any).handlers[0].rejected

      await expect(rejected(error)).rejects.toEqual(error)
      expect(mockElMessage.error).toHaveBeenCalledWith('服务器错误')
    })
  })
})
