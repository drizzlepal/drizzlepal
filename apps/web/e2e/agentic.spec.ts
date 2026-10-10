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

async function openWorkspace(page: Page) {
  await page.goto('/agentic')
  await expect(page.getByRole('heading', { name: '智能体' })).toBeVisible()
}

async function openProviderDrawer(page: Page) {
  await openWorkspace(page)
  await page.getByTestId('open-provider-drawer').click()
  await expect(page.getByTestId('provider-drawer')).toBeVisible()
}

function rowByName(page: Page, name: string) {
  return page.getByTestId('provider-drawer').getByRole('row').filter({ hasText: name })
}

async function createProvider(
  page: Page,
  name: string,
  baseUrl: string,
  apiKey: string,
  model: string,
) {
  await page.getByTestId('provider-create-button').click()
  const dialog = page.getByTestId('provider-create-dialog')
  await expect(dialog).toBeVisible()
  await dialog.getByLabel('名称', { exact: true }).fill(name)
  await dialog.getByLabel('Base URL', { exact: true }).fill(baseUrl)
  await dialog.getByLabel('API Key', { exact: true }).fill(apiKey)
  await dialog.getByLabel('默认模型', { exact: true }).fill(model)
  await dialog.getByRole('button', { name: '保存' }).click()
  await expect(dialog).toBeHidden()
}

test.describe('Agentic 工作台（对话主界面 + 抽屉）', () => {
  test.beforeEach(async ({ page }) => {
    await login(page)
  })

  test('主界面为对话界面，无侧边栏', async ({ page }) => {
    await openWorkspace(page)
    await expect(page.getByTestId('chat-input')).toBeVisible()
    await expect(page.getByTestId('chat-send')).toBeVisible()
    // 不应出现认证侧边栏
    await expect(page.getByText('认证管理后台')).toHaveCount(0)
  })

  test('工具调用抽屉展示占位列表', async ({ page }) => {
    await openWorkspace(page)
    await page.getByTestId('open-tool-drawer').click()
    const drawer = page.getByTestId('tool-drawer')
    await expect(drawer).toBeVisible()
    await expect(drawer.getByText('未实现').first()).toBeVisible()
  })

  test('对话发送后显示「后端未接入」占位回复', async ({ page }) => {
    await openWorkspace(page)
    await page.getByTestId('chat-input').fill('你好')
    await page.getByTestId('chat-send').click()
    const messages = page.getByTestId('chat-messages')
    await expect(messages.getByText('你好')).toBeVisible()
    await expect(messages.getByText(/对话后端尚未接入/)).toBeVisible()
  })

  test('模型提供商抽屉：完整 CRUD', async ({ page }) => {
    await openProviderDrawer(page)

    await createProvider(page, PROVIDER_NAME, PROVIDER_BASE_URL, PROVIDER_API_KEY, PROVIDER_MODEL)
    const row = rowByName(page, PROVIDER_NAME)
    await expect(row).toBeVisible()
    await expect(row).toContainText(PROVIDER_BASE_URL)

    // UPDATE
    await row.getByRole('button', { name: '编辑' }).click()
    const editDialog = page.getByTestId('provider-edit-dialog')
    await expect(editDialog).toBeVisible()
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

  test('提供商表单：必填为空时保存禁用', async ({ page }) => {
    await openProviderDrawer(page)
    await page.getByTestId('provider-create-button').click()
    const dialog = page.getByTestId('provider-create-dialog')
    const save = dialog.getByRole('button', { name: '保存' })
    await expect(save).toBeDisabled()
    await dialog.getByLabel('名称', { exact: true }).fill('only-name')
    await dialog.getByLabel('Base URL', { exact: true }).fill('https://x.example.com')
    await expect(save).toBeDisabled()
    await dialog.getByLabel('API Key', { exact: true }).fill('sk-x')
    await expect(save).toBeEnabled()
  })
})
