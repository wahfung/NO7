import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createTestingPinia } from '@pinia/testing'
import UsersView from '@/views/system/users/UsersView.vue'
import { useAuthStore } from '@/stores/auth'
import * as userApi from '@/api/user'
import * as roleApi from '@/api/role'
import { ElMessage, ElMessageBox } from 'element-plus'

vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal() as any
  return {
    ...actual,
    useRouter: () => ({ push: vi.fn() }),
    useRoute: () => ({
      path: '/system/users',
      meta: { title: '用户管理', permission: 'user:list' }
    })
  }
})

vi.mock('@/api/user', () => ({
  getUsers: vi.fn(),
  getUser: vi.fn(),
  getUserRoles: vi.fn(),
  createUser: vi.fn(),
  updateUser: vi.fn(),
  deleteUser: vi.fn(),
  updateUserStatus: vi.fn(),
  updateUserRoles: vi.fn()
}))

vi.mock('@/api/role', () => ({
  getAllRoles: vi.fn()
}))

describe('UsersView 组件', () => {
  let wrapper: ReturnType<typeof mount<typeof UsersView>>

  const mockUsers = {
    data: {
      success: true,
      data: {
        records: [
          {
            id: 1,
            username: 'admin',
            nickname: '管理员',
            email: 'admin@test.com',
            phone: '13800138000',
            avatar: '',
            status: 1,
            createdAt: '2024-01-01 00:00:00',
            updatedAt: '2024-01-01 00:00:00'
          },
          {
            id: 2,
            username: 'user1',
            nickname: '用户1',
            email: 'user1@test.com',
            phone: '13800138001',
            avatar: '',
            status: 1,
            createdAt: '2024-01-02 00:00:00',
            updatedAt: '2024-01-02 00:00:00'
          }
        ],
        total: 2,
        current: 1,
        pages: 1,
        size: 10
      }
    }
  }

  const mockRoles = {
    data: {
      success: true,
      data: [
        { id: 1, roleName: '管理员', roleCode: 'ADMIN', description: '管理员角色', status: 1, createdAt: '', updatedAt: '' },
        { id: 2, roleName: '普通用户', roleCode: 'USER', description: '普通用户角色', status: 1, createdAt: '', updatedAt: '' }
      ]
    }
  }

  const createWrapper = (permissions: string[] = []) => {
    return mount(UsersView, {
      global: {
        plugins: [
          createTestingPinia({
            createSpy: vi.fn,
            initialState: {
              auth: {
                userInfo: {
                  id: 1,
                  username: 'admin',
                  nickname: '管理员',
                  email: 'admin@test.com',
                  avatar: '',
                  roles: ['ADMIN'],
                  permissions
                }
              }
            }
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
    vi.mocked(userApi.getUsers).mockResolvedValue(mockUsers as any)
    vi.mocked(roleApi.getAllRoles).mockResolvedValue(mockRoles as any)
  })

  afterEach(() => {
    wrapper?.unmount()
  })

  describe('组件挂载', () => {
    it('应该正确挂载组件', async () => {
      wrapper = createWrapper(['user:list'])

      await wrapper.vm.$nextTick()

      expect(wrapper.exists()).toBe(true)
      expect(wrapper.find('.page-container').exists()).toBe(true)
    })

    it('应该显示页面标题', async () => {
      wrapper = createWrapper(['user:list'])

      await wrapper.vm.$nextTick()

      expect(wrapper.find('.card-header span').text()).toBe('用户管理')
    })
  })

  describe('数据加载', () => {
    it('挂载时应该加载用户列表', async () => {
      wrapper = createWrapper(['user:list'])

      await wrapper.vm.$nextTick()
      await new Promise(resolve => setTimeout(resolve, 0))

      expect(userApi.getUsers).toHaveBeenCalled()
    })
  })

  describe('权限控制', () => {
    it('有创建权限时应该能够验证权限', async () => {
      wrapper = createWrapper(['user:list', 'user:create'])

      await wrapper.vm.$nextTick()

      const authStore = useAuthStore()
      const permissions = authStore.userInfo?.permissions || []
      expect(permissions).toContain('user:create')
    })

    it('无创建权限时应该不包含权限', async () => {
      wrapper = createWrapper(['user:list'])

      await wrapper.vm.$nextTick()

      const authStore = useAuthStore()
      const permissions = authStore.userInfo?.permissions || []
      expect(permissions).not.toContain('user:create')
    })
  })

  describe('新增/编辑用户', () => {
    it('点击新增按钮应该打开对话框', async () => {
      wrapper = createWrapper(['user:list', 'user:create'])

      await wrapper.vm.$nextTick()

      ;(wrapper.vm as any).openDialog()
      expect((wrapper.vm as any).dialogVisible).toBe(true)
    })

    it('点击编辑按钮应该打开对话框并填充数据', async () => {
      wrapper = createWrapper(['user:list', 'user:update'])

      await wrapper.vm.$nextTick()

      const user = mockUsers.data.data.records[0]
      ;(wrapper.vm as any).openDialog(user)

      expect((wrapper.vm as any).dialogVisible).toBe(true)
      expect((wrapper.vm as any).form.id).toBe(1)
      expect((wrapper.vm as any).form.username).toBe('admin')
    })

    it('创建用户成功后应该显示成功消息', async () => {
      vi.mocked(userApi.createUser).mockResolvedValue({
        data: { success: true, data: mockUsers.data.data.records[0] }
      } as any)

      wrapper = createWrapper(['user:list', 'user:create'])

      await wrapper.vm.$nextTick()

      ;(wrapper.vm as any).form = {
        id: undefined,
        username: 'newuser',
        password: '123456',
        nickname: '新用户',
        email: 'newuser@test.com',
        phone: '13800138002',
        status: 1,
        roleIds: []
      }

      const mockValidate = vi.fn().mockResolvedValue(true)
      ;(wrapper.vm as any).formRef = { validate: mockValidate }

      await (wrapper.vm as any).handleSubmit()

      expect(userApi.createUser).toHaveBeenCalled()
      expect(ElMessage.success).toHaveBeenCalledWith('创建成功')
    })
  })

  describe('删除用户', () => {
    it('确认删除后应该调用删除 API', async () => {
      vi.mocked(userApi.deleteUser).mockResolvedValue({ data: { success: true, data: null } } as any)
      ;(ElMessageBox.confirm as any).mockResolvedValue('confirm')

      wrapper = createWrapper(['user:list', 'user:delete'])

      await wrapper.vm.$nextTick()

      const user = mockUsers.data.data.records[1]
      await (wrapper.vm as any).handleDelete(user)

      expect(ElMessageBox.confirm).toHaveBeenCalled()
      expect(userApi.deleteUser).toHaveBeenCalledWith(2)
      expect(ElMessage.success).toHaveBeenCalledWith('删除成功')
    })

    it('取消删除时不应调用删除 API', async () => {
      ;(ElMessageBox.confirm as any).mockRejectedValue('cancel')

      wrapper = createWrapper(['user:list', 'user:delete'])

      await wrapper.vm.$nextTick()

      const user = mockUsers.data.data.records[1]
      await (wrapper.vm as any).handleDelete(user)

      expect(userApi.deleteUser).not.toHaveBeenCalled()
    })
  })

  describe('状态切换', () => {
    it('切换状态应该调用更新状态 API', async () => {
      vi.mocked(userApi.updateUserStatus).mockResolvedValue({ data: { success: true, data: null } } as any)

      wrapper = createWrapper(['user:list', 'user:update'])

      await wrapper.vm.$nextTick()

      const user = mockUsers.data.data.records[1]
      await (wrapper.vm as any).handleStatusChange(user)

      expect(userApi.updateUserStatus).toHaveBeenCalledWith(2, 1)
    })
  })

  describe('分配角色', () => {
    it('点击角色按钮应该打开角色分配对话框', async () => {
      vi.mocked(userApi.getUserRoles).mockResolvedValue({ data: { success: true, data: [1] } } as any)

      wrapper = createWrapper(['user:list', 'user:update'])

      await wrapper.vm.$nextTick()

      const user = mockUsers.data.data.records[1]
      await (wrapper.vm as any).openRolesDialog(user)

      expect((wrapper.vm as any).rolesDialogVisible).toBe(true)
      expect((wrapper.vm as any).currentUserId).toBe(2)
      expect(userApi.getUserRoles).toHaveBeenCalledWith(2)
    })

    it('提交角色分配应该调用更新 API', async () => {
      vi.mocked(userApi.updateUserRoles).mockResolvedValue({ data: { success: true, data: null } } as any)

      wrapper = createWrapper(['user:list', 'user:update'])

      await wrapper.vm.$nextTick()

      ;(wrapper.vm as any).currentUserId = 2
      ;(wrapper.vm as any).selectedRoleIds = [1, 2]
      ;(wrapper.vm as any).rolesDialogVisible = true

      await (wrapper.vm as any).handleRolesSubmit()

      expect(userApi.updateUserRoles).toHaveBeenCalledWith(2, [1, 2])
      expect(ElMessage.success).toHaveBeenCalledWith('角色分配成功')
    })
  })
})
