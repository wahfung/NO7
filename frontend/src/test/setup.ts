import { config } from '@vue/test-utils'
import { vi } from 'vitest'

vi.mock('element-plus', async () => {
  const actual = await vi.importActual('element-plus') as any
  return {
    ...actual,
    ElMessage: {
      success: vi.fn(),
      error: vi.fn(),
      warning: vi.fn(),
      info: vi.fn()
    },
    ElMessageBox: {
      confirm: vi.fn(),
      alert: vi.fn(),
      prompt: vi.fn()
    }
  }
})

vi.mock('vue-router', async () => {
  const actual = await vi.importActual('vue-router') as any
  return {
    ...actual,
    useRouter: () => ({
      push: vi.fn(),
      replace: vi.fn(),
      go: vi.fn()
    }),
    useRoute: () => ({
      path: '/',
      query: {},
      params: {},
      meta: {}
    })
  }
})

const localStorageMock = (() => {
  let store: Record<string, string> = {}
  return {
    getItem: vi.fn((key: string) => store[key] || null),
    setItem: vi.fn((key: string, value: string) => {
      store[key] = value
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

config.global.mocks = {
  $router: {
    push: vi.fn()
  }
}
