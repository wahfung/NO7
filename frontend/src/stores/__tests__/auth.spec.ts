import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '../auth'
import * as authApi from '@/api/auth'
import type { LoginForm, LoginResponse, UserInfo } from '@/types'

vi.mock('@/api/auth', () => ({
  login: vi.fn(),
  logout: vi.fn(),
  getCurrentUser: vi.fn()
}))

describe('Auth Store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    vi.clearAllMocks()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  describe('初始化状态', () => {
    it('应该正确初始化 store，token 从 localStorage 读取', () => {
      localStorage.setItem('token', 'test-token')
      localStorage.setItem('refreshToken', 'test-refresh-token')

      const store = useAuthStore()

      expect(store.token).toBe('test-token')
      expect(store.refreshToken).toBe('test-refresh-token')
      expect(store.userInfo).toBeNull()
    })

    it('当 localStorage 为空时，token 应该为空字符串', () => {
      const store = useAuthStore()

      expect(store.token).toBe('')
      expect(store.refreshToken).toBe('')
      expect(store.userInfo).toBeNull()
    })
  })

  describe('计算属性', () => {
    it('isLoggedIn 在 token 存在时返回 true', () => {
      const store = useAuthStore()
      store.token = 'valid-token'
      expect(store.isLoggedIn).toBe(true)
    })

    it('isLoggedIn 在 token 为空时返回 false', () => {
      const store = useAuthStore()
      store.token = ''
      expect(store.isLoggedIn).toBe(false)
    })

    it('permissions 应该返回用户权限列表', () => {
      const store = useAuthStore()
      store.userInfo = {
        id: 1,
        username: 'admin',
        permissions: ['user:list', 'role:list']
      } as UserInfo

      expect(store.permissions).toEqual(['user:list', 'role:list'])
    })

    it('permissions 在 userInfo 为空时返回空数组', () => {
      const store = useAuthStore()
      store.userInfo = null

      expect(store.permissions).toEqual([])
    })

    it('roles 应该返回用户角色列表', () => {
      const store = useAuthStore()
      store.userInfo = {
        id: 1,
        username: 'admin',
        roles: ['ADMIN', 'USER']
      } as UserInfo

      expect(store.roles).toEqual(['ADMIN', 'USER'])
    })

    it('roles 在 userInfo 为空时返回空数组', () => {
      const store = useAuthStore()
      store.userInfo = null

      expect(store.roles).toEqual([])
    })
  })

  describe('hasPermission', () => {
    it('当用户拥有指定权限时返回 true', () => {
      const store = useAuthStore()
      store.userInfo = {
        id: 1,
        username: 'admin',
        permissions: ['user:list', 'role:list']
      } as UserInfo

      expect(store.hasPermission('user:list')).toBe(true)
    })

    it('当用户没有指定权限时返回 false', () => {
      const store = useAuthStore()
      store.userInfo = {
        id: 1,
        username: 'admin',
        permissions: ['user:list']
      } as UserInfo

      expect(store.hasPermission('role:list')).toBe(false)
    })

    it('当 userInfo 为空时返回 false', () => {
      const store = useAuthStore()
      store.userInfo = null

      expect(store.hasPermission('user:list')).toBe(false)
    })
  })

  describe('hasRole', () => {
    it('当用户拥有指定角色时返回 true', () => {
      const store = useAuthStore()
      store.userInfo = {
        id: 1,
        username: 'admin',
        roles: ['ADMIN', 'USER']
      } as UserInfo

      expect(store.hasRole('ADMIN')).toBe(true)
    })

    it('当用户没有指定角色时返回 false', () => {
      const store = useAuthStore()
      store.userInfo = {
        id: 1,
        username: 'user',
        roles: ['USER']
      } as UserInfo

      expect(store.hasRole('ADMIN')).toBe(false)
    })

    it('当 userInfo 为空时返回 false', () => {
      const store = useAuthStore()
      store.userInfo = null

      expect(store.hasRole('ADMIN')).toBe(false)
    })
  })

  describe('login', () => {
    it('登录成功时应该更新 token 和用户信息', async () => {
      const mockResponse = {
        data: {
          data: {
            accessToken: 'new-access-token',
            refreshToken: 'new-refresh-token',
            userInfo: {
              id: 1,
              username: 'admin',
              nickname: '管理员'
            } as UserInfo
          }
        }
      }
      vi.mocked(authApi.login).mockResolvedValue(mockResponse as any)

      const store = useAuthStore()
      const loginForm: LoginForm = { username: 'admin', password: '123456' }

      const result = await store.login(loginForm)

      expect(authApi.login).toHaveBeenCalledWith(loginForm)
      expect(store.token).toBe('new-access-token')
      expect(store.refreshToken).toBe('new-refresh-token')
      expect(store.userInfo).toEqual({
        id: 1,
        username: 'admin',
        nickname: '管理员'
      })
      expect(localStorage.getItem('token')).toBe('new-access-token')
      expect(localStorage.getItem('refreshToken')).toBe('new-refresh-token')
      expect(result).toEqual(mockResponse.data.data)
    })

    it('登录失败时应该抛出错误', async () => {
      const error = new Error('用户名或密码错误')
      vi.mocked(authApi.login).mockRejectedValue(error)

      const store = useAuthStore()
      const loginForm: LoginForm = { username: 'admin', password: 'wrong' }

      await expect(store.login(loginForm)).rejects.toThrow('用户名或密码错误')
      expect(store.token).toBe('')
      expect(store.userInfo).toBeNull()
    })
  })

  describe('fetchUserInfo', () => {
    it('token 存在时成功获取用户信息', async () => {
      const mockUserInfo = {
        id: 1,
        username: 'admin',
        nickname: '管理员',
        permissions: ['user:list']
      } as UserInfo

      vi.mocked(authApi.getCurrentUser).mockResolvedValue({
        data: { data: mockUserInfo }
      } as any)

      const store = useAuthStore()
      store.token = 'valid-token'

      const result = await store.fetchUserInfo()

      expect(authApi.getCurrentUser).toHaveBeenCalled()
      expect(store.userInfo).toEqual(mockUserInfo)
      expect(result).toEqual(mockUserInfo)
    })

    it('token 为空时直接返回 null', async () => {
      const store = useAuthStore()
      store.token = ''

      const result = await store.fetchUserInfo()

      expect(authApi.getCurrentUser).not.toHaveBeenCalled()
      expect(result).toBeNull()
    })

    it('获取用户信息失败时应该调用 logout', async () => {
      vi.mocked(authApi.getCurrentUser).mockRejectedValue(new Error('Token 过期'))

      const store = useAuthStore()
      store.token = 'invalid-token'
      store.userInfo = { id: 1, username: 'admin' } as UserInfo
      localStorage.setItem('token', 'invalid-token')

      const result = await store.fetchUserInfo()

      expect(store.token).toBe('')
      expect(store.userInfo).toBeNull()
      expect(result).toBeNull()
    })
  })

  describe('logout', () => {
    it('正常退出登录应该清除所有状态', async () => {
      vi.mocked(authApi.logout).mockResolvedValue({ data: { data: null } } as any)

      const store = useAuthStore()
      store.token = 'test-token'
      store.refreshToken = 'test-refresh-token'
      store.userInfo = { id: 1, username: 'admin' } as UserInfo
      localStorage.setItem('token', 'test-token')
      localStorage.setItem('refreshToken', 'test-refresh-token')

      await store.logout()

      expect(authApi.logout).toHaveBeenCalled()
      expect(store.token).toBe('')
      expect(store.refreshToken).toBe('')
      expect(store.userInfo).toBeNull()
      expect(localStorage.getItem('token')).toBeNull()
      expect(localStorage.getItem('refreshToken')).toBeNull()
    })

    it('token 为空时也应该清除本地状态', async () => {
      const store = useAuthStore()
      store.token = ''
      store.refreshToken = 'test-refresh-token'
      store.userInfo = { id: 1, username: 'admin' } as UserInfo

      await store.logout()

      expect(authApi.logout).not.toHaveBeenCalled()
      expect(store.token).toBe('')
      expect(store.refreshToken).toBe('')
      expect(store.userInfo).toBeNull()
    })

    it('logout API 调用失败时也应该清除本地状态', async () => {
      vi.mocked(authApi.logout).mockRejectedValueOnce(new Error('网络错误'))

      const store = useAuthStore()
      store.token = 'test-token'
      store.refreshToken = 'test-refresh-token'
      store.userInfo = { id: 1, username: 'admin' } as UserInfo
      localStorage.setItem('token', 'test-token')

      // 不应该抛出错误，因为 logout 方法捕获了错误
      await expect(store.logout()).resolves.not.toThrow()

      expect(store.token).toBe('')
      expect(store.refreshToken).toBe('')
      expect(store.userInfo).toBeNull()
      expect(localStorage.getItem('token')).toBeNull()
    })
  })
})
