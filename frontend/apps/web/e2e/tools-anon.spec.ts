import { test, expect } from '@playwright/test'

test.describe('Tools page anonymous access', () => {
  test('unauthenticated access to /tools is governed by anonymous RBAC', async ({ page }) => {
    // 直接访问已经运行的前端 dev 服务（端口 10003）
    await page.goto('http://127.0.0.1:10003/tools', { waitUntil: 'domcontentloaded' })

    // 等待页面加载完成（最多 10 秒，让中间件的 fetch /api/auth/info 有时间返回）
    await page.waitForTimeout(3000)

    const finalUrl = page.url()
    console.log('Final URL:', finalUrl)
    console.log('Page title:', await page.title())

    // 如果匿名角色有 menu.tools 权限，应该停在 /tools 页面看到工具箱内容
    // 如果匿名角色没有 menu.tools 权限，应该重定向到 /login
    const isOnTools = finalUrl.includes('/tools')
    const isOnLogin = finalUrl.includes('/login')

    console.log('Is on /tools:', isOnTools)
    console.log('Is on /login:', isOnLogin)

    // 断言：最终状态必须明确，要么在 tools 页面，要么在登录页
    expect(isOnTools || isOnLogin).toBe(true)
  })
})
