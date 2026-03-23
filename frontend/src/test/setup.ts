import { config } from '@vue/test-utils'
import { vi } from 'vitest'

// Mock ElementPlus CSS imports
vi.mock('element-plus/theme-chalk/base.css', () => ({}))
vi.mock('element-plus/theme-chalk/index.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-message.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-message-box.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-button.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-input.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-form.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-menu.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-header.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-aside.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-main.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-container.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-dropdown.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-dropdown-menu.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-dropdown-item.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-avatar.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-card.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-row.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-col.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-icon.css', () => ({}))
vi.mock('element-plus/theme-chalk/el-tag.css', () => ({}))

// 配置 Vue Test Utils
config.global.stubs = {
  // 全局 stub 配置
}
