import { test, expect } from '@playwright/test';

test.describe('Backup Management', () => {
  test.beforeEach(async ({ page }) => {
    // 登录（前端 dev 服务器通过 GATEWAY_BASE_URL 代理 API 到后端 9005）
    await page.goto('/login');
    await expect(page.getByPlaceholder('用户名或用户编码')).toBeVisible({ timeout: 10000 });
    await page.getByPlaceholder('用户名或用户编码').fill('admin');
    await page.getByPlaceholder('密码').fill('Admin@123456');
    await page.getByRole('button', { name: '登录' }).click();
    await expect(page).toHaveURL('/', { timeout: 15000 });

    // 进入系统设置页并打开「数据备份」抽屉分区
    await page.goto('/auth/settings');
    await expect(page).toHaveURL('/auth/settings', { timeout: 15000 });
    await page.getByRole('button', { name: '用户菜单' }).click();
    await page.getByRole('menuitem', { name: '系统设置' }).click();
    await expect(
      page.getByRole('button', { name: '数据备份' }),
    ).toBeVisible({ timeout: 10000 });
  });

  async function openBackupPanel(page: import('@playwright/test').Page) {
    await page.getByRole('button', { name: '数据备份' }).click();
  }

  async function backupRowCount(page: import('@playwright/test').Page) {
    return page.locator('table tbody tr').count();
  }

  test('backup panel renders with operation buttons', async ({ page }) => {
    await openBackupPanel(page);

    await expect(page.getByRole('button', { name: /立即备份/ })).toBeVisible();
    await expect(
      page.getByRole('button', { name: /导入本地备份/ }),
    ).toBeVisible();
  });

  test('export creates a backup record', async ({ page }) => {
    await openBackupPanel(page);

    const before = await backupRowCount(page);

    await page.getByRole('button', { name: /立即备份/ }).click();
    await expect(page.getByRole('button', { name: /备份中…/ })).toBeVisible();
    await expect(page.getByRole('button', { name: /立即备份/ })).toBeVisible({
      timeout: 120000,
    });

    const after = await backupRowCount(page);
    expect(after).toBeGreaterThan(before);
    console.log(`Backup export: ${before} -> ${after} records`);
  });

  test('download and import stored backup flows', async ({ page }) => {
    await openBackupPanel(page);

    // 确保至少有一条备份记录
    const rows = page.locator('table tbody tr');
    if ((await rows.count()) === 0) {
      await page.getByRole('button', { name: /立即备份/ }).click();
      await expect(page.getByRole('button', { name: /立即备份/ })).toBeVisible({
        timeout: 120000,
      });
    }

    const firstRow = rows.first();
    await firstRow.getByRole('button', { name: /^下载$/ }).click();
    await page.waitForTimeout(1000);

    await firstRow.getByRole('button', { name: /^导入$/ }).click();
    const dialog = page.getByRole('dialog', { name: '导入备份' });
    await expect(dialog).toBeVisible({ timeout: 5000 });
    await expect(dialog).toHaveText(/覆盖同主键数据/);
    await dialog.getByRole('button', { name: '导入' }).click();

    await expect(dialog).not.toBeVisible({ timeout: 60000 });
    console.log('Download and import stored backup flow completed.');
  });

  test('delete backup removes the record', async ({ page }) => {
    await openBackupPanel(page);

    // 先导出一条，确保可删除
    await page.getByRole('button', { name: /立即备份/ }).click();
    await expect(page.getByRole('button', { name: /立即备份/ })).toBeVisible({
      timeout: 120000,
    });

    const rows = page.locator('table tbody tr');
    const beforeCount = await rows.count();
    expect(beforeCount).toBeGreaterThan(0);

    await rows.first().getByRole('button', { name: /^删除$/ }).click();
    const dialog = page.getByRole('dialog', { name: '删除备份' });
    await expect(dialog).toBeVisible({ timeout: 5000 });
    await dialog.getByRole('button', { name: '删除' }).click();

    await expect(page.locator('table tbody tr')).toHaveCount(beforeCount - 1, {
      timeout: 30000,
    });
    console.log(`Backup delete: ${beforeCount} -> ${beforeCount - 1} records`);
  });
});
