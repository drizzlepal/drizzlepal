import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import os from 'node:os'
import path from 'node:path'
import { afterEach, vi } from 'vitest'

// 测试环境将文件日志默认写入系统临时目录，避免污染工作区
if (!process.env.API_LOG_DIR) {
  process.env.API_LOG_DIR = path.join(os.tmpdir(), 'drizzlepal-web-test-logs')
}

// Cleanup after each test
afterEach(() => {
  cleanup()
})

// Mock Next.js router
vi.mock('next/navigation', () => ({
  useRouter: () => ({
    push: vi.fn(),
    replace: vi.fn(),
    prefetch: vi.fn(),
    back: vi.fn(),
  }),
  usePathname: () => '/',
  // 真实实现只对 redirect()/notFound() 等框架控制异常重新抛出；测试中为无操作即可
  unstable_rethrow: () => {},
}))

// Mock sessionStorage
const mockStorage = {
  getItem: vi.fn(),
  setItem: vi.fn(),
  removeItem: vi.fn(),
  clear: vi.fn(),
}
Object.defineProperty(window, 'sessionStorage', {
  value: mockStorage,
})

// Mock ResizeObserver (jsdom 环境缺少此 API，Table 组件使用它)
class ResizeObserver {
  observe = vi.fn()
  unobserve = vi.fn()
  disconnect = vi.fn()
}
vi.stubGlobal('ResizeObserver', ResizeObserver)

// Mock window.matchMedia (jsdom 环境缺少此 API，ThemeProvider 使用它)
const mockMatchMedia = vi.fn().mockImplementation(query => ({
  matches: false,
  media: query,
  onchange: null,
  addListener: vi.fn(),
  removeListener: vi.fn(),
  addEventListener: vi.fn(),
  removeEventListener: vi.fn(),
  dispatchEvent: vi.fn(),
}))
Object.defineProperty(window, 'matchMedia', {
  writable: true,
  value: mockMatchMedia,
})

// Ensure matches property is accessible
mockMatchMedia("(prefers-color-scheme: dark)").matches = false

// Mock window.localStorage (jsdom 环境需要，ThemeProvider 使用它)
const localStorageMock = {
  getItem: vi.fn(),
  setItem: vi.fn(),
  removeItem: vi.fn(),
  clear: vi.fn(),
}
Object.defineProperty(window, 'localStorage', {
  writable: true,
  value: localStorageMock,
})
