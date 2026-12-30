import process from 'node:process'
import { defineConfig, devices } from '@playwright/test'

const baseUrl = process.env.PLAYWRIGHT_BASE_URL || 'http://127.0.0.1:13000'

export default defineConfig({
  testDir: './e2e',
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: process.env.CI ? 1 : undefined,
  reporter: 'html',
  use: {
    baseURL: baseUrl,
    trace: 'on-first-retry',
  },
  expect: {
    timeout: 15000,
  },
  projects: [
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] },
    },
  ],
  webServer: {
    // 网关地址可用 GATEWAY_BASE_URL 环境变量覆盖（如联调时指向临时后端实例）
    command:
      'APP_ENV=test GATEWAY_BASE_URL=${GATEWAY_BASE_URL:-http://127.0.0.1:9005} node node_modules/next/dist/bin/next dev -p 13000',
    url: baseUrl,
    reuseExistingServer: false,
    timeout: 120000,
  },
})
