import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/stores/auth'
import * as authApi from '@/api/auth'

vi.mock('@/api/auth', () => ({
  login: vi.fn(),
  logout: vi.fn(),
  getCurrentUser: vi.fn(),
  refreshToken: vi.fn()
}))

vi.mock('@/router', () => ({
  default: {
    push: vi.fn()
  }
}))

describe('Auth Store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    localStorage.clear()
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  describe('初始状态', () => {
    it('应该正确初始化默认状态', () => {
      const store = useAuthStore()

      expect(store.token).toBe('')
      expect(store.refreshToken).toBe('')
      expect(store.userInfo).toBeNull()
      expect(store.isLoggedIn).toBe(false)
      expect(store.permissions).toEqual([])
      expect(store.roles).toEqual([])
    })

    it('应该从 localStorage 恢复 token', () => {
      localStorage.setItem('token', 'existing-token')
      localStorage.setItem('refreshToken', 'existing-refresh-token')

      setActivePinia(createPinia())
      const store = useAuthStore()

      expect(localStorage.getItem('token')).toBe('existing-token')
      expect(localStorage.getItem('refreshToken')).toBe('existing-refresh-token')
      expect(store.token).toBe('existing-token')
      expect(store.refreshToken).toBe('existing-refresh-token')
      expect(store.isLoggedIn).toBe(true)
    })
  })

  describe('login action', () => {
    it('登录成功时应该正确更新状态', async () => {
      const mockResponse = {
        data: {
          success: true,
          data: {
            accessToken: 'test-token',
            refreshToken: 'test-refresh-token',
            tokenType: 'Bearer',
            expiresIn: 3600,
            userInfo: {
              id: 1,
              username: 'admin',
              nickname: '管理员',
              email: 'admin@test.com',
              avatar: '',
              roles: ['ADMIN'],
              permissions: ['user:list', 'user:create']
            }
          }
        }
      }

      vi.mocked(authApi.login).mockResolvedValue(mockResponse as any)

      const store = useAuthStore()
      const result = await store.login({ username: 'admin', password: '123456' })

      expect(authApi.login).toHaveBeenCalledWith({ username: 'admin', password: '123456' })
      expect(store.token).toBe('test-token')
      expect(store.refreshToken).toBe('test-refresh-token')
      expect(store.userInfo?.username).toBe('admin')
      expect(store.userInfo?.roles).toEqual(['ADMIN'])
      expect(store.userInfo?.permissions).toEqual(['user:list', 'user:create'])
      expect(store.isLoggedIn).toBe(true)
      expect(localStorage.getItem('token')).toBe('test-token')
      expect(localStorage.getItem('refreshToken')).toBe('test-refresh-token')
      expect(result).toEqual(mockResponse.data.data)
    })

    it('登录失败时应该抛出错误', async () => {
      const error = new Error('用户名或密码错误')
      vi.mocked(authApi.login).mockRejectedValue(error)

      const store = useAuthStore()

      await expect(store.login({ username: 'wrong', password: 'wrong' })).rejects.toThrow('用户名或密码错误')

      expect(store.token).toBe('')
      expect(store.isLoggedIn).toBe(false)
    })
  })

  describe('logout action', () => {
    it('登出时应该清除所有状态', async () => {
      vi.mocked(authApi.logout).mockResolvedValue({} as any)

      const store = useAuthStore()
      store.token = 'test-token'
      store.refreshToken = 'test-refresh-token'
      store.userInfo = {
        id: 1,
        username: 'admin',
        nickname: '管理员',
        email: 'admin@test.com',
        avatar: '',
        roles: ['ADMIN'],
        permissions: []
      }

      await store.logout()

      expect(authApi.logout).toHaveBeenCalled()
      expect(store.token).toBe('')
      expect(store.refreshToken).toBe('')
      expect(store.userInfo).toBeNull()
      expect(localStorage.getItem('token')).toBeNull()
      expect(localStorage.getItem('refreshToken')).toBeNull()
    })

    it('登出 API 失败时仍应清除本地状态', async () => {
      vi.mocked(authApi.logout).mockRejectedValue(new Error('Network error'))

      const store = useAuthStore()
      store.token = 'test-token'
      store.refreshToken = 'test-refresh-token'
      store.userInfo = {
        id: 1,
        username: 'admin',
        nickname: '管理员',
        email: 'admin@test.com',
        avatar: '',
        roles: ['ADMIN'],
        permissions: []
      }

      try {
        await store.logout()
      } catch (e) {
        // logout 内部 catch 了错误，不应该抛出
      }

      expect(store.token).toBe('')
      expect(store.refreshToken).toBe('')
      expect(store.userInfo).toBeNull()
    })

    it('无 token 时不应调用登出 API', async () => {
      const store = useAuthStore()
      store.token = ''

      await store.logout()

      expect(authApi.logout).not.toHaveBeenCalled()
    })
  })

  describe('fetchUserInfo action', () => {
    it('获取用户信息成功时应该更新 userInfo', async () => {
      const mockUserInfo = {
        id: 1,
        username: 'admin',
        nickname: '管理员',
        email: 'admin@test.com',
        avatar: '',
        roles: ['ADMIN'],
        permissions: ['user:list']
      }

      vi.mocked(authApi.getCurrentUser).mockResolvedValue({
        data: { success: true, data: mockUserInfo }
      } as any)

      const store = useAuthStore()
      store.token = 'test-token'

      const result = await store.fetchUserInfo()

      expect(authApi.getCurrentUser).toHaveBeenCalled()
      expect(store.userInfo).toEqual(mockUserInfo)
      expect(result).toEqual(mockUserInfo)
    })

    it('无 token 时应该返回 null', async () => {
      const store = useAuthStore()
      store.token = ''

      const result = await store.fetchUserInfo()

      expect(authApi.getCurrentUser).not.toHaveBeenCalled()
      expect(result).toBeNull()
    })

    it('获取用户信息失败时应该清除状态', async () => {
      vi.mocked(authApi.getCurrentUser).mockRejectedValue(new Error('Unauthorized'))

      const store = useAuthStore()
      store.token = 'test-token'
      store.userInfo = {
        id: 1,
        username: 'admin',
        nickname: '管理员',
        email: 'admin@test.com',
        avatar: '',
        roles: ['ADMIN'],
        permissions: []
      }

      const result = await store.fetchUserInfo()

      expect(result).toBeNull()
      expect(store.token).toBe('')
      expect(store.userInfo).toBeNull()
    })
  })

  describe('hasPermission 方法', () => {
    it('用户拥有权限时应该返回 true', () => {
      const store = useAuthStore()
      store.userInfo = {
        id: 1,
        username: 'admin',
        nickname: '管理员',
        email: 'admin@test.com',
        avatar: '',
        roles: ['ADMIN'],
        permissions: ['user:list', 'user:create', 'user:delete']
      }

      expect(store.hasPermission('user:list')).toBe(true)
      expect(store.hasPermission('user:create')).toBe(true)
    })

    it('用户没有权限时应该返回 false', () => {
      const store = useAuthStore()
      store.userInfo = {
        id: 1,
        username: 'user',
        nickname: '普通用户',
        email: 'user@test.com',
        avatar: '',
        roles: ['USER'],
        permissions: ['user:list']
      }

      expect(store.hasPermission('user:delete')).toBe(false)
      expect(store.hasPermission('admin:manage')).toBe(false)
    })

    it('用户信息为空时应该返回 false', () => {
      const store = useAuthStore()
      store.userInfo = null

      expect(store.hasPermission('user:list')).toBe(false)
    })
  })

  describe('hasRole 方法', () => {
    it('用户拥有角色时应该返回 true', () => {
      const store = useAuthStore()
      store.userInfo = {
        id: 1,
        username: 'admin',
        nickname: '管理员',
        email: 'admin@test.com',
        avatar: '',
        roles: ['ADMIN', 'SUPER_ADMIN'],
        permissions: []
      }

      expect(store.hasRole('ADMIN')).toBe(true)
      expect(store.hasRole('SUPER_ADMIN')).toBe(true)
    })

    it('用户没有角色时应该返回 false', () => {
      const store = useAuthStore()
      store.userInfo = {
        id: 1,
        username: 'user',
        nickname: '普通用户',
        email: 'user@test.com',
        avatar: '',
        roles: ['USER'],
        permissions: []
      }

      expect(store.hasRole('ADMIN')).toBe(false)
    })

    it('用户信息为空时应该返回 false', () => {
      const store = useAuthStore()
      store.userInfo = null

      expect(store.hasRole('ADMIN')).toBe(false)
    })
  })

  describe('computed 属性', () => {
    it('isLoggedIn 应该正确反映登录状态', () => {
      const store = useAuthStore()

      expect(store.isLoggedIn).toBe(false)

      store.token = 'some-token'
      expect(store.isLoggedIn).toBe(true)

      store.token = ''
      expect(store.isLoggedIn).toBe(false)
    })

    it('permissions 应该返回用户的权限列表', () => {
      const store = useAuthStore()

      expect(store.permissions).toEqual([])

      store.userInfo = {
        id: 1,
        username: 'admin',
        nickname: '管理员',
        email: 'admin@test.com',
        avatar: '',
        roles: ['ADMIN'],
        permissions: ['user:list', 'user:create']
      }

      expect(store.permissions).toEqual(['user:list', 'user:create'])
    })

    it('roles 应该返回用户的角色列表', () => {
      const store = useAuthStore()

      expect(store.roles).toEqual([])

      store.userInfo = {
        id: 1,
        username: 'admin',
        nickname: '管理员',
        email: 'admin@test.com',
        avatar: '',
        roles: ['ADMIN', 'USER'],
        permissions: []
      }

      expect(store.roles).toEqual(['ADMIN', 'USER'])
    })
  })
})
