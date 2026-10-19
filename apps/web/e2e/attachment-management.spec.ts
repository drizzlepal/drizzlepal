import { test, expect } from '@playwright/test';

test.describe('Attachment Management', () => {
  test.beforeEach(async ({ page }) => {
    // 登录（前端 dev 服务器通过 GATEWAY_BASE_URL 代理 API 到后端 9005）
    await page.goto('/login');
    await expect(page.getByPlaceholder('用户名或用户编码')).toBeVisible({ timeout: 10000 });
    await page.getByPlaceholder('用户名或用户编码').fill('admin');
    await page.getByPlaceholder('密码').fill('Admin@123456');
    await page.getByRole('button', { name: '登录' }).click();
    await expect(page).toHaveURL('/', { timeout: 15000 });
  });

  test('attachment management dialog opens and lists attachments', async ({
    page,
  }) => {
    // 进入内容管理页
    await page.goto('/contents');
    await expect(page).toHaveURL('/contents', { timeout: 10000 });

    // 打开附件管理弹窗
    await page.getByRole('button', { name: '附件管理' }).click();
    const dialog = page.getByRole('dialog', { name: '附件管理' });
    await expect(dialog).toBeVisible({ timeout: 5000 });

    // 表格列头：包含“关联内容标题”
    await expect(page.getByText('关联内容标题')).toBeVisible();

    // 附件行至少存在一条
    const rows = dialog.locator('table tbody tr');
    await expect(rows.first()).toBeVisible({ timeout: 5000 });

    console.log(`Attachment list rendered with ${await rows.count()} rows`);
  });

  test('keyword search filters attachments by filename', async ({ page }) => {
    await page.goto('/contents');
    await page.getByRole('button', { name: '附件管理' }).click();
    const dialog = page.getByRole('dialog', { name: '附件管理' });
    await expect(dialog).toBeVisible();

    // 先获取初始行数
    const initialRows = dialog.locator('table tbody tr');
    const initialCount = await initialRows.count();
    expect(initialCount).toBeGreaterThan(0);

    // 输入关键字搜索（使用实际存在的文件名关键字）
    const searchInput = dialog.getByPlaceholder('搜索文件名或内容标题');
    await searchInput.fill('fig-c');
    await page.waitForTimeout(1500);

    const filteredRows = dialog.locator('table tbody tr');
    const filteredCount = await filteredRows.count();
    expect(filteredCount).toBeGreaterThan(0);
    expect(filteredCount).toBeLessThanOrEqual(initialCount);

    console.log(`Keyword search: ${initialCount} -> ${filteredCount} rows`);
  });

  test('type filter shows only selected attachment kind', async ({ page }) => {
    await page.goto('/contents');
    await page.getByRole('button', { name: '附件管理' }).click();
    const dialog = page.getByRole('dialog', { name: '附件管理' });
    await expect(dialog).toBeVisible();

    // 打开类型下拉，选择 IMAGE
    await dialog.getByText('全部类型', { exact: false }).first().click();
    await page.getByRole('option', { name: '图片' }).click();
    await page.waitForTimeout(1500);

    // 所有行的类型列应包含“图片”
    const rows = dialog.locator('table tbody tr');
    const rowCount = await rows.count();
    expect(rowCount).toBeGreaterThan(0);

    // 逐行检查类型单元格：类型列显示“图片”
    let allImage = true;
    for (let i = 0; i < rowCount; i++) {
      const row = rows.nth(i);
      const cells = row.locator('td');
      const cellCount = await cells.count();
      // 类型列通常在第4个 td（索引3）：文件名、内容标题、内容ID、类型
      for (let j = 0; j < cellCount; j++) {
        const text = await cells.nth(j).textContent();
        if (text && text.includes('图片')) {
          break; // 找到了类型列
        }
        if (j === cellCount - 1) {
          allImage = false;
        }
      }
    }
    expect(allImage).toBeTruthy();

    console.log(`Type filter IMAGE: ${rowCount} rows all show 图片`);
  });

  test('archived filter toggles archived attachments', async ({ page }) => {
    await page.goto('/contents');
    await page.getByRole('button', { name: '附件管理' }).click();
    const dialog = page.getByRole('dialog', { name: '附件管理' });
    await expect(dialog).toBeVisible();

    // 默认显示“正常”附件（非归档）
    const normalRows = dialog.locator('table tbody tr');
    const normalCount = await normalRows.count();

    // 切换 Tab 到“归档附件”
    await page.getByRole('tab', { name: '归档附件' }).click();
    await page.waitForTimeout(1000);

    const archivedRows = dialog.locator('table tbody tr');
    const archivedCount = await archivedRows.count();

    // 归档 Tab 下应显示归档态附件（或显示“无归档附件”）
    const emptyMsg = page.getByText('暂无归档附件');
    const hasArchived = await archivedCount > 0;
    const isEmpty = await emptyMsg.isVisible();
    expect(hasArchived || isEmpty).toBeTruthy();

    console.log(`Archived filter: ${normalCount} normal -> ${archivedCount} archived rows`);
  });

  test('pagination control is present', async ({ page }) => {
    await page.goto('/contents');
    await page.getByRole('button', { name: '附件管理' }).click();
    const dialog = page.getByRole('dialog', { name: '附件管理' });
    await expect(dialog).toBeVisible();

    // 确认分页器存在
    const pagination = dialog.locator('nav, [class*="pagination"]').first();
    await expect(pagination).toBeVisible({ timeout: 5000 });

    const rows = dialog.locator('table tbody tr');
    const firstPageCount = await rows.count();
    expect(firstPageCount).toBeGreaterThan(0);

    console.log(`Pagination: first page shows ${firstPageCount} rows`);
  });

  test('sorting control is present', async ({ page }) => {
    await page.goto('/contents');
    await page.getByRole('button', { name: '附件管理' }).click();
    const dialog = page.getByRole('dialog', { name: '附件管理' });
    await expect(dialog).toBeVisible();

    // 验证页面上存在排序相关文本（Select 触发器或选项文本）
    const sortText = page.getByText(/按上传时间排序|文件大小/, { exact: false });
    await expect(sortText.first()).toBeVisible({ timeout: 5000 });

    // 验证页面无错误，列表正常刷新
    const rows = dialog.locator('table tbody tr');
    await expect(rows.first()).toBeVisible({ timeout: 5000 });

    console.log('Sort controls present and list renders correctly.');
  });

  test('clicking content title opens content detail dialog', async ({ page }) => {
    await page.goto('/contents');
    await page.getByRole('button', { name: '附件管理' }).click();
    const dialog = page.getByRole('dialog', { name: '附件管理' });
    await expect(dialog).toBeVisible();

    // 找到第一个有 contentTitle 按钮的行
    const rows = dialog.locator('table tbody tr');
    const rowCount = await rows.count();
    expect(rowCount).toBeGreaterThan(0);

    let foundTitleButton = false;
    for (let i = 0; i < rowCount; i++) {
      const titleButton = rows.nth(i).locator('td').locator('button').first();
      if (await titleButton.isVisible()) {
        await titleButton.click();
        foundTitleButton = true;
        break;
      }
    }

    if (foundTitleButton) {
      // 应打开内容详情弹窗
      const detailDialog = page.getByRole('dialog', { name: /内容详情/ });
      await expect(detailDialog).toBeVisible({ timeout: 5000 });

      // 弹窗应显示内容标题
      await expect(detailDialog.getByRole('heading')).toContainText('内容详情：', {
        timeout: 5000,
      });

      console.log('Content title click opens detail dialog successfully.');
    } else {
      console.log('No row has a content title button, skipping detail dialog test');
    }
  });
});
