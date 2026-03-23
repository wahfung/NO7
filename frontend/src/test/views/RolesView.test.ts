import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createTestingPinia } from '@pinia/testing'
import RolesView from '@/views/system/roles/RolesView.vue'
import { useAuthStore } from '@/stores/auth'
import * as roleApi from '@/api/role'
import * as permissionApi from '@/api/permission'
import { ElMessage, ElMessageBox } from 'element-plus'

vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal() as any
  return {
    ...actual,
    useRouter: () => ({ push: vi.fn() }),
    useRoute: () => ({
      path: '/system/roles',
      meta: { title: '角色管理', permission: 'role:list' }
    })
  }
})

vi.mock('@/api/role', () => ({
  getRoles: vi.fn(),
  getAllRoles: vi.fn(),
  getRole: vi.fn(),
  getRolePermissions: vi.fn(),
  createRole: vi.fn(),
  updateRole: vi.fn(),
  deleteRole: vi.fn(),
  updateRolePermissions: vi.fn()
}))

vi.mock('@/api/permission', () => ({
  getAllPermissions: vi.fn()
}))

describe('RolesView 组件', () => {
  let wrapper: ReturnType<typeof mount<typeof RolesView>>

  const mockRoles = {
    data: {
      success: true,
      data: {
        records: [
          {
            id: 1,
            roleName: '管理员',
            roleCode: 'ADMIN',
            description: '管理员角色',
            status: 1,
            createdAt: '2024-01-01 00:00:00',
            updatedAt: '2024-01-01 00:00:00'
          },
          {
            id: 2,
            roleName: '普通用户',
            roleCode: 'USER',
            description: '普通用户角色',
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

  const mockPermissions = {
    data: {
      success: true,
      data: [
        { id: 1, permissionName: '用户列表', permissionCode: 'user:list', apiPath: '/api/users', method: 'GET', description: '', status: 1, createdAt: '', updatedAt: '' },
        { id: 2, permissionName: '创建用户', permissionCode: 'user:create', apiPath: '/api/users', method: 'POST', description: '', status: 1, createdAt: '', updatedAt: '' }
      ]
    }
  }

  const createWrapper = (permissions: string[] = []) => {
    return mount(RolesView, {
      global: {
        plugins: [
          createTestingPinia({
            createSpy: vi.fn(),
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
  })
}

  beforeEach(() => {
    vi.clearAllMocks()
    vi.mocked(roleApi.getRoles).mockResolvedValue(mockRoles as any)
    vi.mocked(permissionApi.getAllPermissions).mockResolvedValue(mockPermissions as any)
  })

  afterEach(() => {
    wrapper?.unmount()
  })

  describe('组件挂载', () => {
    it('应该正确挂载组件', async () => {
      wrapper = createWrapper(['role:list'])

      await wrapper.vm.$nextTick()

      expect(wrapper.exists()).toBe(true)
      expect(wrapper.find('.page-container').exists()).toBe(true)
    })

    it('应该显示页面标题', async () => {
      wrapper = createWrapper(['role:list'])

      await wrapper.vm.$nextTick()

      expect(wrapper.find('.card-header span').text()).toBe('角色管理')
    })
  })

  describe('数据加载', () => {
    it('挂载时应该加载角色列表', async () => {
      wrapper = createWrapper(['role:list'])

      await wrapper.vm.$nextTick()
      await new Promise(resolve => setTimeout(resolve, 0))

      expect(roleApi.getRoles).toHaveBeenCalled()
    })
  })

  describe('权限控制', () => {
    it('有创建权限时应该能够验证权限', async () => {
      wrapper = createWrapper(['role:list', 'role:create'])

      await wrapper.vm.$nextTick()

      const authStore = useAuthStore()
      const permissions = authStore.userInfo?.permissions || []
      expect(permissions).toContain('role:create')
    })

    it('无创建权限时应该不包含权限', async () => {
      wrapper = createWrapper(['role:list'])

      await wrapper.vm.$nextTick()

      const authStore = useAuthStore()
      const permissions = authStore.userInfo?.permissions || []
      expect(permissions).not.toContain('role:create')
    })
  })

  describe('新增/编辑角色', () => {
    it('点击新增按钮应该打开对话框', async () => {
      wrapper = createWrapper(['role:list', 'role:create'])

      await wrapper.vm.$nextTick()

      ;(wrapper.vm as any).openDialog()
      expect((wrapper.vm as any).dialogVisible).toBe(true)
    })

    it('点击编辑按钮应该打开对话框并填充数据', async () => {
      wrapper = createWrapper(['role:list', 'role:update'])

      await wrapper.vm.$nextTick()

      const role = mockRoles.data.data.records[0]
      ;(wrapper.vm as any).openDialog(role)

      expect((wrapper.vm as any).dialogVisible).toBe(true)
      expect((wrapper.vm as any).form.id).toBe(1)
      expect((wrapper.vm as any).form.roleName).toBe('管理员')
      expect((wrapper.vm as any).form.roleCode).toBe('ADMIN')
    })

    it('创建角色成功后应该显示成功消息', async () => {
      vi.mocked(roleApi.createRole).mockResolvedValue({
        data: { success: true, data: mockRoles.data.data.records[0] }
      } as any)

      wrapper = createWrapper(['role:list', 'role:create'])

      await wrapper.vm.$nextTick()

      ;(wrapper.vm as any).form = {
        id: undefined,
        roleName: '新角色',
        roleCode: 'NEW_ROLE',
        description: '新角色描述',
        status: 1,
        permissionIds: []
      }

      const mockValidate = vi.fn().mockResolvedValue(true)
      ;(wrapper.vm as any).formRef = { validate: mockValidate }

      await (wrapper.vm as any).handleSubmit()

      expect(roleApi.createRole).toHaveBeenCalled()
      expect(ElMessage.success).toHaveBeenCalledWith('创建成功')
    })
  })

  describe('删除角色', () => {
    it('确认删除后应该调用删除 API', async () => {
      vi.mocked(roleApi.deleteRole).mockResolvedValue({ data: { success: true, data: null } } as any)
      ;(ElMessageBox.confirm as any).mockResolvedValue('confirm')

      wrapper = createWrapper(['role:list', 'role:delete'])

      await wrapper.vm.$nextTick()

      const role = mockRoles.data.data.records[1]
      await (wrapper.vm as any).handleDelete(role)

      expect(ElMessageBox.confirm).toHaveBeenCalled()
      expect(roleApi.deleteRole).toHaveBeenCalledWith(2)
      expect(ElMessage.success).toHaveBeenCalledWith('删除成功')
    })

    it('取消删除时不应调用删除 API', async () => {
      ;(ElMessageBox.confirm as any).mockRejectedValue('cancel')

      wrapper = createWrapper(['role:list', 'role:delete'])

      await wrapper.vm.$nextTick()

      const role = mockRoles.data.data.records[1]
      await (wrapper.vm as any).handleDelete(role)

      expect(roleApi.deleteRole).not.toHaveBeenCalled()
    })
  })

  describe('分配权限', () => {
    it('点击权限按钮应该打开权限分配对话框', async () => {
      vi.mocked(roleApi.getRolePermissions).mockResolvedValue({ data: { success: true, data: [1, 2] } } as any)

      wrapper = createWrapper(['role:list', 'role:update'])

      await wrapper.vm.$nextTick()

      const role = mockRoles.data.data.records[1]
      await (wrapper.vm as any).openPermissionsDialog(role)

      expect((wrapper.vm as any).permissionsDialogVisible).toBe(true)
      expect((wrapper.vm as any).currentRoleId).toBe(2)
      expect(roleApi.getRolePermissions).toHaveBeenCalledWith(2)
    })

    it('提交权限分配应该调用更新 API', async () => {
      vi.mocked(roleApi.updateRolePermissions).mockResolvedValue({ data: { success: true, data: null } } as any)

      wrapper = createWrapper(['role:list', 'role:update'])

      await wrapper.vm.$nextTick()

      ;(wrapper.vm as any).currentRoleId = 2
      ;(wrapper.vm as any).selectedPermissionIds = [1, 2]
      ;(wrapper.vm as any).permissionsDialogVisible = true

      await (wrapper.vm as any).handlePermissionsSubmit()

      expect(roleApi.updateRolePermissions).toHaveBeenCalledWith(2, [1, 2])
      expect(ElMessage.success).toHaveBeenCalledWith('权限分配成功')
    })
  })
})
