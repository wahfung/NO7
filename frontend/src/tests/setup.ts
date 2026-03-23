// 测试环境设置文件

// Mock Element Plus 样式
vi.mock('element-plus/dist/index.css', () => ({}))
vi.mock('element-plus/theme-chalk/base.css', () => ({}))

// 全局配置 Element Plus 组件
import { config } from '@vue/test-utils'

// Mock Element Plus 组件
config.global.stubs = config.global.stubs || {}
Object.assign(config.global.stubs, {
  'el-icon': true,
  'el-button': true,
  'el-input': true,
  'el-form': true,
  'el-form-item': true,
  'el-message': true,
  'el-message-box': true,
  'el-container': true,
  'el-aside': true,
  'el-menu': true,
  'el-menu-item': true,
  'el-sub-menu': true,
  'el-header': true,
  'el-breadcrumb': true,
  'el-breadcrumb-item': true,
  'el-dropdown': true,
  'el-dropdown-menu': true,
  'el-dropdown-item': true,
  'el-avatar': true,
  'el-main': true,
  'el-table': true,
  'el-table-column': true,
  'el-pagination': true,
  'el-dialog': true,
  'el-select': true,
  'el-option': true,
  'el-switch': true,
  'el-card': true,
  'el-row': true,
  'el-col': true,
  'el-statistic': true
})

// 全局 Mock
globalThis.ResizeObserver = vi.fn().mockImplementation(() => ({
  observe: vi.fn(),
  unobserve: vi.fn(),
  disconnect: vi.fn()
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

// Mock scrollTo
window.scrollTo = vi.fn()