import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { createTestingPinia } from '@pinia/testing'
import PermissionsView from '@/views/system/permissions/PermissionsView.vue'
import { useAuthStore } from '@/stores/auth'
import * as permissionApi from '@/api/permission'
import { ElMessage, ElMessageBox } from 'element-plus'

vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal() as any
  return {
    ...actual,
    useRouter: () => ({ push: vi.fn() }),
    useRoute: () => ({
      path: '/system/permissions',
      meta: { title: '权限管理', permission: 'permission:list' }
    })
  }
})

vi.mock('@/api/permission', () => ({
  getPermissions: vi.fn(),
  getPermission: vi.fn(),
  createPermission: vi.fn(),
  updatePermission: vi.fn(),
  deletePermission: vi.fn()
}))

describe('PermissionsView 组件', () => {
  let wrapper: ReturnType<typeof mount<typeof PermissionsView>>

  const mockPermissions = {
    data: {
      success: true,
      data: {
        records: [
          {
            id: 1,
            permissionName: '用户列表',
            permissionCode: 'user:list',
            apiPath: '/api/users',
            method: 'GET',
            description: '查看用户列表',
            status: 1,
            createdAt: '2024-01-01 00:00:00',
            updatedAt: '2024-01-01 00:00:00'
          },
          {
            id: 2,
            permissionName: '创建用户',
            permissionCode: 'user:create',
            apiPath: '/api/users',
            method: 'POST',
            description: '创建新用户',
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

  const createWrapper = (permissions: string[] = []) => {
    return mount(PermissionsView, {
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
    vi.mocked(permissionApi.getPermissions).mockResolvedValue(mockPermissions as any)
  })

  afterEach(() => {
    wrapper?.unmount()
  })

  describe('组件挂载', () => {
    it('应该正确挂载组件', async () => {
      wrapper = createWrapper(['permission:list'])

      await wrapper.vm.$nextTick()

      expect(wrapper.exists()).toBe(true)
      expect(wrapper.find('.page-container').exists()).toBe(true)
    })

    it('应该显示页面标题', async () => {
      wrapper = createWrapper(['permission:list'])

      await wrapper.vm.$nextTick()

      expect(wrapper.find('.card-header span').text()).toBe('权限管理')
    })
  })

  describe('数据加载', () => {
    it('挂载时应该加载权限列表', async () => {
      wrapper = createWrapper(['permission:list'])

      await wrapper.vm.$nextTick()
      await new Promise(resolve => setTimeout(resolve, 0))

      expect(permissionApi.getPermissions).toHaveBeenCalled()
    })
  })

  describe('权限控制', () => {
    it('有创建权限时应该能够验证权限', async () => {
      wrapper = createWrapper(['permission:list', 'permission:create'])

      await wrapper.vm.$nextTick()

      const authStore = useAuthStore()
      const permissions = authStore.userInfo?.permissions || []
      expect(permissions).toContain('permission:create')
    })

    it('无创建权限时应该不包含权限', async () => {
      wrapper = createWrapper(['permission:list'])

      await wrapper.vm.$nextTick()

      const authStore = useAuthStore()
      const permissions = authStore.userInfo?.permissions || []
      expect(permissions).not.toContain('permission:create')
    })
  })

  describe('新增/编辑权限', () => {
    it('点击新增按钮应该打开对话框', async () => {
      wrapper = createWrapper(['permission:list', 'permission:create'])

      await wrapper.vm.$nextTick()

      ;(wrapper.vm as any).openDialog()
      expect((wrapper.vm as any).dialogVisible).toBe(true)
    })

    it('点击编辑按钮应该打开对话框并填充数据', async () => {
      wrapper = createWrapper(['permission:list', 'permission:update'])

      await wrapper.vm.$nextTick()

      const permission = mockPermissions.data.data.records[0]
      ;(wrapper.vm as any).openDialog(permission)

      expect((wrapper.vm as any).dialogVisible).toBe(true)
      expect((wrapper.vm as any).form.id).toBe(1)
      expect((wrapper.vm as any).form.permissionName).toBe('用户列表')
      expect((wrapper.vm as any).form.permissionCode).toBe('user:list')
    })

    it('创建权限成功后应该显示成功消息', async () => {
      vi.mocked(permissionApi.createPermission).mockResolvedValue({
        data: { success: true, data: mockPermissions.data.data.records[0] }
      } as any)

      wrapper = createWrapper(['permission:list', 'permission:create'])

      await wrapper.vm.$nextTick()

      ;(wrapper.vm as any).form = {
        id: undefined,
        permissionName: '新权限',
        permissionCode: 'new:permission',
        apiPath: '/api/new',
        method: 'GET',
        description: '新权限描述',
        status: 1
      }

      const mockValidate = vi.fn().mockResolvedValue(true)
      ;(wrapper.vm as any).formRef = { validate: mockValidate }

      await (wrapper.vm as any).handleSubmit()

      expect(permissionApi.createPermission).toHaveBeenCalled()
      expect(ElMessage.success).toHaveBeenCalledWith('创建成功')
    })
  })

  describe('删除权限', () => {
    it('确认删除后应该调用删除 API', async () => {
      vi.mocked(permissionApi.deletePermission).mockResolvedValue({ data: { success: true, data: null } } as any)
      ;(ElMessageBox.confirm as any).mockResolvedValue('confirm')

      wrapper = createWrapper(['permission:list', 'permission:delete'])

      await wrapper.vm.$nextTick()

      const permission = mockPermissions.data.data.records[1]
      await (wrapper.vm as any).handleDelete(permission)

      expect(ElMessageBox.confirm).toHaveBeenCalled()
      expect(permissionApi.deletePermission).toHaveBeenCalledWith(2)
      expect(ElMessage.success).toHaveBeenCalledWith('删除成功')
    })

    it('取消删除时不应调用删除 API', async () => {
      ;(ElMessageBox.confirm as any).mockRejectedValue('cancel')

      wrapper = createWrapper(['permission:list', 'permission:delete'])

      await wrapper.vm.$nextTick()

      const permission = mockPermissions.data.data.records[1]
      await (wrapper.vm as any).handleDelete(permission)

      expect(permissionApi.deletePermission).not.toHaveBeenCalled()
    })
  })
})
