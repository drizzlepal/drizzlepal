import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'
import path from 'path'

export default defineConfig({
  plugins: [react()],
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test/setup.ts'],
    include: ['src/**/*.{test,spec}.{js,mjs,cjs,ts,mts,cts,jsx,tsx}', 'app/**/*.{test,spec}.{js,mjs,cjs,ts,mts,cts,jsx,tsx}'],
    alias: {
      '@': path.resolve(__dirname, './'),
      '@workspace/commons': path.resolve(__dirname, '../../packages/commons/src'),
      '@workspace/domains-common': path.resolve(__dirname, '../../packages/domains/common/src'),
      '@workspace/domains-auth': path.resolve(__dirname, '../../packages/domains/auth/src'),
      '@workspace/domains-tag': path.resolve(__dirname, '../../packages/domains/tag/src'),
      '@workspace/domains-schedule': path.resolve(__dirname, '../../packages/domains/schedule/src'),
      '@workspace/domains-content': path.resolve(__dirname, '../../packages/domains/content/src'),
      '@workspace/domains-resume': path.resolve(__dirname, '../../packages/domains/resume/src'),
      '@workspace/domains-agentic': path.resolve(__dirname, '../../packages/domains/agentic/src'),
      '@workspace/domains-audit': path.resolve(__dirname, '../../packages/domains/audit/src'),
      '@workspace/domains-port': path.resolve(__dirname, '../../packages/domains/port/src'),
      '@workspace/domains-tool': path.resolve(__dirname, '../../packages/domains/tool/src'),
      '@workspace/ui': path.resolve(__dirname, '../../packages/ui/src'),
      '@workspace/business-ui': path.resolve(__dirname, '../../packages/business-ui/src'),
    },
  },
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './'),
      '@workspace/commons': path.resolve(__dirname, '../../packages/commons/src'),
      '@workspace/domains-common': path.resolve(__dirname, '../../packages/domains/common/src'),
      '@workspace/domains-auth': path.resolve(__dirname, '../../packages/domains/auth/src'),
      '@workspace/domains-tag': path.resolve(__dirname, '../../packages/domains/tag/src'),
      '@workspace/domains-schedule': path.resolve(__dirname, '../../packages/domains/schedule/src'),
      '@workspace/domains-content': path.resolve(__dirname, '../../packages/domains/content/src'),
      '@workspace/domains-resume': path.resolve(__dirname, '../../packages/domains/resume/src'),
      '@workspace/domains-agentic': path.resolve(__dirname, '../../packages/domains/agentic/src'),
      '@workspace/domains-audit': path.resolve(__dirname, '../../packages/domains/audit/src'),
      '@workspace/domains-port': path.resolve(__dirname, '../../packages/domains/port/src'),
      '@workspace/domains-tool': path.resolve(__dirname, '../../packages/domains/tool/src'),
      '@workspace/ui': path.resolve(__dirname, '../../packages/ui/src'),
      '@workspace/business-ui': path.resolve(__dirname, '../../packages/business-ui/src'),
    },
  },
})
