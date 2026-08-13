import { test, expect } from '@playwright/test'

test.describe('Login Flow', () => {
  test('complete login flow - from login page to home', async ({ page }) => {
    await page.goto('/login')
    
    await expect(page.getByPlaceholder('用户名或用户编码')).toBeVisible()
    await expect(page.getByPlaceholder('密码')).toBeVisible()
    await expect(page.getByRole('button', { name: '登录' })).toBeVisible()
    
    await page.getByPlaceholder('用户名或用户编码').fill('admin')
    await page.getByPlaceholder('密码').fill('Admin@123456')
    await page.getByRole('button', { name: '登录' }).click()
    
    await expect(page).toHaveURL('/')
  })

  test('shows error on invalid credentials', async ({ page }) => {
    await page.goto('/login')
    
    await page.getByPlaceholder('用户名或用户编码').fill('wronguser')
    await page.getByPlaceholder('密码').fill('wrongpass')
    await page.getByRole('button', { name: '登录' }).click()
    
    await expect(page.getByText('用户名或密码错误')).toBeVisible()
  })

  test('shows loading state during login', async ({ page }) => {
    await page.goto('/login')
    
    await page.getByPlaceholder('用户名或用户编码').fill('admin')
    await page.getByPlaceholder('密码').fill('Admin@123456')
    
    const loginButton = page.getByRole('button', { name: '登录' })
    await loginButton.click()
    
    await expect(page.getByRole('button', { name: '登录中...' })).toBeVisible()
  })

  test('shows test account info on login page', async ({ page }) => {
    await page.goto('/login')
    
    await expect(page.getByText('测试账号：')).toBeVisible()
    await expect(page.getByText('admin / Admin@123456')).toBeVisible()
  })
})

test.describe('Logout Flow', () => {
  test('logout redirects to login page', async ({ page }) => {
    await page.goto('/login')
    
    await page.getByPlaceholder('用户名或用户编码').fill('admin')
    await page.getByPlaceholder('密码').fill('Admin@123456')
    await page.getByRole('button', { name: '登录' }).click()
    
    await expect(page).toHaveURL('/')
    
    await page.getByRole('button', { name: '用户菜单' }).click()
    await page.getByText('退出登录').click()

    await expect(page).toHaveURL('/')
    await expect(page.getByRole('button', { name: '登录' })).toBeVisible()
    await expect(page.getByText('退出登录')).toHaveCount(0)
  })
})
