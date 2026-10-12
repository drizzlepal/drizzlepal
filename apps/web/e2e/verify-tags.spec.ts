import { test, expect } from '@playwright/test';

test('verify tag management UI fields', async ({ page }) => {
  // Login
  await page.goto('http://127.0.0.1:13000/login');
  await page.getByPlaceholder('用户名').fill('admin');
  await page.getByPlaceholder('密码').fill('Admin@123456');
  await page.getByRole('button', { name: '登录' }).click();
  
  // Wait for login to succeed - either redirect to home or to tags page if we go there directly
  await expect(page).toHaveURL(/.*\//, { timeout: 10000 });
  
  // Navigate to tags page
  await page.goto('http://127.0.0.1:13000/tags');
  await expect(page).toHaveURL('/tags', { timeout: 10000 });
  
  // Check table headers for usage count
  const headers = await page.locator('table thead th').allTextContents();
  console.log('Table headers:', headers);
  expect(headers).toContain('使用次数'); // Chinese for usage count
  
  // Click edit on the first row (assuming there is at least one tag)
  const firstEditButton = page.locator('table tbody tr').first().locator('button:has-text("编辑")');
  await expect(firstEditButton).toBeEnabled({ timeout: 5000 });
  await firstEditButton.click();
  
  // Wait for dialog to appear
  const dialog = page.locator('dialog:has-text("编辑标签")');
  await expect(dialog).toBeVisible({ timeout: 5000 });
  
  // Check that slug and aliases fields are present in the dialog
  const slugInput = dialog.locator('input[id="tag-slug"]');
  const aliasesTextarea = dialog.locator('textarea[id="tag-aliases"]');
  
  await expect(slugInput).toBeVisible();
  await expect(aliasesTextarea).toBeVisible();
  
  // Check placeholders
  await expect(slugInput).toHaveAttribute('placeholder', '留空由后端按名称生成');
  await expect(aliasesTextarea).toHaveAttribute('placeholder', '每行一个别名，或使用逗号分隔');
  
  console.log('All tag management UI fields are present as expected.');
});
