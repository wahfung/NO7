import { setActivePinia, createPinia } from 'pinia'
import { createTestingPinia } from '@pinia/testing'
import { describe, it, expect, beforeEach, vi } from 'vitest'
import { useAuthStore } from '@/stores/auth'
import * as authApi from '@/api/auth'
import type { UserInfo, LoginResponse } from '@/types'

// Mock API 模块
vi.mock('@/api/auth', () => ({
  login: vi.fn(),
  logout: vi.fn(),
  getCurrentUser: vi.fn()
}))

// Mock localStorage
const localStorageMock = (() => {
  let store: Record<string, string> = {}
  return {
    getItem: vi.fn((key: string) => store[key] || null),
    setItem: vi.fn((key: string, value: string) => {
      store[key] = value.toString()
    }),
    removeItem: vi.fn((key: string) => {
      delete store[key]
    }),
    clear: vi.fn(() => {
      store = {}
    })
  }
})()
Object.defineProperty(window, 'localStorage', { value: localStorageMock })

describe('Auth Store', () => {
  beforeEach(() => {
    // 重置所有 mock
    vi.clearAllMocks()
    localStorageMock.clear()
    
    // 创建测试用的 Pinia
    setActivePinia(createPinia())
  })

  it('初始化状态正确', () => {
    const store = useAuthStore()
    expect(store.token).toBe('')
    expect(store.refreshToken).toBe('')
    expect(store.userInfo).toBeNull()
    expect(store.isLoggedIn).toBe(false)
    expect(store.permissions).toEqual([])
    expect(store.roles).toEqual([])
  })

  it('初始化时从 localStorage 读取 token', () => {
    localStorageMock.getItem.mockReturnValueOnce('test-token')
    localStorageMock.getItem.mockReturnValueOnce('test-refresh-token')
    
    const store = useAuthStore()
    expect(store.token).toBe('test-token')
    expect(store.refreshToken).toBe('test-refresh-token')
  })

  it('hasPermission 权限检查正确', () => {
    const store = useAuthStore()
    
    // 没有用户信息时返回 false
    expect(store.hasPermission('user:list')).toBe(false)
    
    // 设置用户信息后检查权限
    store.userInfo = {
      id: 1,
      username: 'admin',
      nickname: '管理员',
      permissions: ['user:list', 'user:create'],
      roles: ['admin']
    } as UserInfo
    
    expect(store.hasPermission('user:list')).toBe(true)
    expect(store.hasPermission('user:delete')).toBe(false)
  })

  it('hasRole 角色检查正确', () => {
    const store = useAuthStore()
    
    // 没有用户信息时返回 false
    expect(store.hasRole('admin')).toBe(false)
    
    // 设置用户信息后检查角色
    store.userInfo = {
      id: 1,
      username: 'admin',
      nickname: '管理员',
      permissions: [],
      roles: ['admin', 'user']
    } as UserInfo
    
    expect(store.hasRole('admin')).toBe(true)
    expect(store.hasRole('guest')).toBe(false)
  })

  it('login 成功时更新状态并保存到 localStorage', async () => {
    const mockLoginResponse: LoginResponse = {
      accessToken: 'test-access-token',
      refreshToken: 'test-refresh-token',
      userInfo: {
        id: 1,
        username: 'admin',
        nickname: '管理员',
        permissions: ['user:list'],
        roles: ['admin']
      }
    }

    vi.mocked(authApi.login).mockResolvedValueOnce({
      data: {
        code: 200,
        message: 'success',
        data: mockLoginResponse
      }
    })

    const store = useAuthStore()
    const result = await store.login({ username: 'admin', password: '123456' })

    // 验证 API 被调用
    expect(authApi.login).toHaveBeenCalledWith({ username: 'admin', password: '123456' })
    
    // 验证状态更新
    expect(store.token).toBe('test-access-token')
    expect(store.refreshToken).toBe('test-refresh-token')
    expect(store.userInfo).toEqual(mockLoginResponse.userInfo)
    expect(store.isLoggedIn).toBe(true)
    
    // 验证 localStorage
    expect(localStorageMock.setItem).toHaveBeenCalledWith('token', 'test-access-token')
    expect(localStorageMock.setItem).toHaveBeenCalledWith('refreshToken', 'test-refresh-token')
    
    // 验证返回结果
    expect(result).toEqual(mockLoginResponse)
  })

  it('login 失败时抛出错误', async () => {
    const mockError = new Error('登录失败')
    vi.mocked(authApi.login).mockRejectedValueOnce(mockError)

    const store = useAuthStore()
    
    await expect(store.login({ username: 'admin', password: 'wrong' })).rejects.toThrow('登录失败')
    
    // 验证状态未更新
    expect(store.token).toBe('')
    expect(store.isLoggedIn).toBe(false)
  })

  it('fetchUserInfo 成功时更新用户信息', async () => {
    const mockUserInfo: UserInfo = {
      id: 1,
      username: 'admin',
      nickname: '管理员',
      permissions: ['user:list'],
      roles: ['admin']
    }

    vi.mocked(authApi.getCurrentUser).mockResolvedValueOnce({
      data: {
        code: 200,
        message: 'success',
        data: mockUserInfo
      }
    })

    const store = useAuthStore()
    store.token = 'test-token'
    
    const result = await store.fetchUserInfo()

    expect(authApi.getCurrentUser).toHaveBeenCalled()
    expect(store.userInfo).toEqual(mockUserInfo)
    expect(result).toEqual(mockUserInfo)
  })

  it('fetchUserInfo 没有 token 时返回 null', async () => {
    const store = useAuthStore()
    store.token = ''
    
    const result = await store.fetchUserInfo()

    expect(authApi.getCurrentUser).not.toHaveBeenCalled()
    expect(result).toBeNull()
  })

  it('fetchUserInfo 失败时调用 logout', async () => {
    vi.mocked(authApi.getCurrentUser).mockRejectedValueOnce(new Error('获取用户信息失败'))

    const store = useAuthStore()
    store.token = 'test-token'
    store.userInfo = { id: 1, username: 'admin' } as UserInfo
    
    // 直接调用 fetchUserInfo 并验证 logout 行为
    const result = await store.fetchUserInfo()

    // 验证状态已清除
    expect(store.token).toBe('')
    expect(store.userInfo).toBeNull()
    expect(result).toBeNull()
  })

  it('logout 成功时清除状态和 localStorage', async () => {
    vi.mocked(authApi.logout).mockResolvedValueOnce({
      data: {
        code: 200,
        message: 'success',
        data: undefined
      }
    })

    const store = useAuthStore()
    store.token = 'test-token'
    store.refreshToken = 'test-refresh-token'
    store.userInfo = { id: 1, username: 'admin' } as UserInfo

    await store.logout()

    // 验证 API 被调用
    expect(authApi.logout).toHaveBeenCalled()
    
    // 验证状态已清除
    expect(store.token).toBe('')
    expect(store.refreshToken).toBe('')
    expect(store.userInfo).toBeNull()
    expect(store.isLoggedIn).toBe(false)
    
    // 验证 localStorage 已清除
    expect(localStorageMock.removeItem).toHaveBeenCalledWith('token')
    expect(localStorageMock.removeItem).toHaveBeenCalledWith('refreshToken')
  })

  it('logout 没有 token 时不调用 API 但清除状态', async () => {
    const store = useAuthStore()
    store.token = ''
    store.userInfo = { id: 1, username: 'admin' } as UserInfo

    await store.logout()

    // 验证 API 未被调用
    expect(authApi.logout).not.toHaveBeenCalled()
    
    // 验证状态已清除
    expect(store.userInfo).toBeNull()
  })

  it('logout API 失败时仍然清除状态', async () => {
    vi.mocked(authApi.logout).mockRejectedValueOnce(new Error('网络错误'))

    const store = useAuthStore()
    store.token = 'test-token'
    store.userInfo = { id: 1, username: 'admin' } as UserInfo

    // 即使 API 失败，logout 也应该清除状态（使用 finally）
    try {
      await store.logout()
    } catch (e) {
      // 忽略错误，因为我们在测试 finally 块的行为
    }

    expect(store.token).toBe('')
    expect(store.userInfo).toBeNull()
  })
})