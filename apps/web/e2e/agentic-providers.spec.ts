import { test, expect, type Page } from '@playwright/test'

const UNIQUE = Date.now().toString(36)
const PROVIDER_NAME = `e2e-provider-${UNIQUE}`
const PROVIDER_BASE_URL = 'https://e2e.example.com/v1'
const PROVIDER_API_KEY = `sk-e2e-${UNIQUE}`
const PROVIDER_MODEL = 'gpt-4o-e2e'

const UPDATED_BASE_URL = 'https://e2e-updated.example.com/v1'
const UPDATED_MODEL = 'claude-e2e'

async function login(page: Page) {
  await page.goto('/login')
  await page.getByPlaceholder('用户名或用户编码').fill('admin')
  await page.getByPlaceholder('密码').fill('Admin@123456')
  await page.getByRole('button', { name: '登录' }).click()
  await expect(page).toHaveURL('/')
}

async function openProviders(page: Page) {
  await page.goto('/agentic/providers')
  await expect(page.getByRole('heading', { name: '提供商管理' })).toBeVisible()
  await expect(page.getByRole('button', { name: '新增提供商' })).toBeVisible({ timeout: 15000 })
}

function rowByName(page: Page, name: string) {
  return page.getByRole('row').filter({ hasText: name })
}

async function createProvider(
  page: Page,
  name: string,
  baseUrl: string,
  apiKey: string,
  model: string,
) {
  await page.getByRole('button', { name: '新增提供商' }).click()
  const dialog = page.getByRole('dialog')
  await expect(dialog.getByText('新增提供商')).toBeVisible()
  await dialog.getByLabel('名称', { exact: true }).fill(name)
  await dialog.getByLabel('Base URL', { exact: true }).fill(baseUrl)
  await dialog.getByLabel('API Key', { exact: true }).fill(apiKey)
  await dialog.getByLabel('默认模型', { exact: true }).fill(model)
  await dialog.getByRole('button', { name: '保存' }).click()
  await expect(dialog).toBeHidden()
}

test.describe('Agentic Providers 前后端集成（RSC + server actions → 单体后端）', () => {
  test.beforeEach(async ({ page }) => {
    await login(page)
  })

  test('页面加载并展示列表', async ({ page }) => {
    await openProviders(page)
  })

  test('完整 CRUD：创建 → 列表可见 → 编辑 → 更新可见 → 删除 → 消失', async ({ page }) => {
    await openProviders(page)

    // CREATE
    await createProvider(page, PROVIDER_NAME, PROVIDER_BASE_URL, PROVIDER_API_KEY, PROVIDER_MODEL)

    const row = rowByName(page, PROVIDER_NAME)
    await expect(row).toBeVisible()
    await expect(row).toContainText(PROVIDER_BASE_URL)
    await expect(row).toContainText(PROVIDER_MODEL)

    // UPDATE
    await row.getByRole('button', { name: '编辑' }).click()
    const editDialog = page.getByRole('dialog')
    await expect(editDialog.getByText('编辑提供商')).toBeVisible()
    await editDialog.getByLabel('Base URL', { exact: true }).fill(UPDATED_BASE_URL)
    await editDialog.getByLabel('默认模型', { exact: true }).fill(UPDATED_MODEL)
    await editDialog.getByRole('button', { name: '保存' }).click()
    await expect(editDialog).toBeHidden()

    const updatedRow = rowByName(page, PROVIDER_NAME)
    await expect(updatedRow).toContainText(UPDATED_BASE_URL)
    await expect(updatedRow).toContainText(UPDATED_MODEL)

    // DELETE
    await updatedRow.getByRole('button', { name: '删除' }).click()
    const confirmDialog = page.getByRole('dialog').filter({ hasText: '删除提供商' })
    await confirmDialog.getByRole('button', { name: '删除' }).click()
    await expect(rowByName(page, PROVIDER_NAME)).toHaveCount(0)
  })

  test('表单校验：名称/Base URL/API Key 为空时保存按钮禁用', async ({ page }) => {
    await openProviders(page)
    await page.getByRole('button', { name: '新增提供商' }).click()
    const dialog = page.getByRole('dialog')
    const save = dialog.getByRole('button', { name: '保存' })
    await expect(save).toBeDisabled()
    await dialog.getByLabel('名称', { exact: true }).fill('only-name')
    await expect(save).toBeDisabled()
    await dialog.getByLabel('Base URL', { exact: true }).fill('https://x.example.com')
    await expect(save).toBeDisabled()
    await dialog.getByLabel('API Key', { exact: true }).fill('sk-x')
    await expect(save).toBeEnabled()
  })

  test('搜索：按名称过滤列表', async ({ page }) => {
    await openProviders(page)
    await createProvider(page, PROVIDER_NAME, PROVIDER_BASE_URL, PROVIDER_API_KEY, PROVIDER_MODEL)
    await expect(rowByName(page, PROVIDER_NAME)).toBeVisible()

    await page.getByPlaceholder('搜索…').fill(PROVIDER_NAME)
    await expect(rowByName(page, PROVIDER_NAME)).toBeVisible()

    // 清理
    await rowByName(page, PROVIDER_NAME).getByRole('button', { name: '删除' }).click()
    const confirmDialog = page.getByRole('dialog').filter({ hasText: '删除提供商' })
    await confirmDialog.getByRole('button', { name: '删除' }).click()
    await expect(rowByName(page, PROVIDER_NAME)).toHaveCount(0)
  })
})
