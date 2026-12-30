import { expect, test } from "@playwright/test";

/**
 * 无限画布联调 e2e：匿名访问、绘制/文字、共享画布自动保存与刷新恢复、
 * 图片上传经后端 MinIO 代理加载。
 * 运行前需要后端网关可用（默认 9005，可用 GATEWAY_BASE_URL 覆盖指向临时实例）。
 */

// 8x8 纯红 PNG，用于验证上传与 raw 代理加载
const RED_PNG_BASE64 =
  "iVBORw0KGgoAAAANSUhEUgAAAAgAAAAICAIAAABLbSncAAAAEklEQVR4nGP4z8CAFWEXHbQSACj/P8Fu7N9hAAAAAElFTkSuQmCC";

const CANVAS_MAIN = "main";
const SYNC_STATUS = "[data-canvas-sync-status]";

/** 等待共享画布加载完成（状态不再是 loading）。 */
async function waitForCanvasLoaded(page: import("@playwright/test").Page) {
  await expect(page.locator(SYNC_STATUS)).not.toHaveAttribute(
    "data-canvas-sync-status",
    "loading",
    { timeout: 15000 },
  );
}

/** 在画布中央偏左的位置落笔（避开顶部工具栏）。 */
async function drawAt(page: import("@playwright/test").Page, dx: number, dy: number) {
  const box = await page.locator(CANVAS_MAIN).boundingBox();
  if (!box) throw new Error("画布容器不可见");
  const x = box.x + box.width / 2 + dx;
  const y = box.y + box.height / 2 + dy;
  await page.mouse.move(x, y);
  await page.mouse.down();
  await page.mouse.move(x + 60, y + 30, { steps: 5 });
  await page.mouse.up();
}

test.describe("无限画布（共享画布）", () => {
  // 所有用例编辑的是同一份全局共享画布，并发写会触发乐观锁冲突重载，
  // 因此串行执行（顺序在单 worker 中完成，避免用例互相顶掉对方的写入）。
  test.describe.configure({ mode: "serial" });

  test.beforeEach(async ({ page }) => {
    await page.goto("/canvas");
    await waitForCanvasLoaded(page);
  });

  test("匿名访问：工具栏可用，画笔与文字写入并自动保存到共享画布", async ({ page }) => {
    // 未登录也能看到全部工具入口
    for (const tool of ["select", "pan", "pen", "text", "eraser"]) {
      await expect(page.locator(`[data-tool="${tool}"]`)).toBeVisible();
    }

    // 画笔绘制一条笔迹
    await page.locator('[data-tool="pen"]').click();
    await drawAt(page, -120, 40);
    await expect(page.locator("svg path").first()).toBeVisible();

    // 文字工具：点击画布出现编辑器，输入后 Esc 提交
    // 共享画布可能已有其他用户内容，断言一律按唯一文本/最新元素限定
    const uniqueText = `联调${Date.now()}`;
    const uniqueTextItem = page.locator('[data-canvas-item="text"]', {
      hasText: uniqueText,
    });
    await page.locator('[data-tool="text"]').click();
    const box = await page.locator(CANVAS_MAIN).boundingBox();
    if (!box) throw new Error("画布容器不可见");
    await page.mouse.click(box.x + box.width / 2, box.y + box.height / 2);
    await page.locator("[data-canvas-editor]").fill(uniqueText);
    await page.keyboard.press("Escape");
    await expect(uniqueTextItem).toHaveText(uniqueText);

    // 撤销刚提交的文字，再重做恢复
    await page.locator('[aria-label="撤销"]').click();
    await expect(uniqueTextItem).toHaveCount(0);
    await page.locator('[aria-label="重做"]').click();
    await expect(uniqueTextItem).toHaveText(uniqueText);

    // 防抖 600ms 后自动保存到服务端
    await expect(page.locator(SYNC_STATUS)).toHaveText(/已保存 · 版本 \d+/, {
      timeout: 10000,
    });
    await expect(page.locator(SYNC_STATUS)).toHaveAttribute(
      "data-canvas-sync-status",
      "saved",
    );
  });

  test("刷新页面后共享画布内容从服务端恢复", async ({ page }) => {
    const uniqueText = `刷新恢复${Date.now()}`;
    const uniqueTextItem = page.locator('[data-canvas-item="text"]', {
      hasText: uniqueText,
    });
    await page.locator('[data-tool="text"]').click();
    const box = await page.locator(CANVAS_MAIN).boundingBox();
    if (!box) throw new Error("画布容器不可见");
    await page.mouse.click(box.x + box.width / 2 - 60, box.y + box.height / 2 - 60);
    await page.locator("[data-canvas-editor]").fill(uniqueText);
    await page.keyboard.press("Escape");
    await expect(uniqueTextItem).toHaveText(uniqueText);
    await expect(page.locator(SYNC_STATUS)).toHaveText(/已保存 · 版本 \d+/, {
      timeout: 10000,
    });

    // 刷新：内容应从共享画布接口重新加载
    await page.reload();
    await waitForCanvasLoaded(page);
    await expect(uniqueTextItem).toHaveText(uniqueText);
  });

  test("上传图片存入 MinIO 并经 raw 代理加载", async ({ page }) => {
    await page.locator('input[type="file"]').setInputFiles({
      name: "red.png",
      mimeType: "image/png",
      buffer: Buffer.from(RED_PNG_BASE64, "base64"),
    });

    // 图片元素出现且 src 指向后端 raw 代理（新上传的图片在 DOM 末尾）
    const image = page.locator('[data-canvas-item="image"] img').last();
    await expect(image).toBeVisible({ timeout: 10000 });
    await expect(image).toHaveAttribute(
      "src",
      /^\/api\/canvases\/assets\/[^/]+\/raw$/,
    );

    // 浏览器经代理实际加载成功（naturalWidth > 0）
    await expect
      .poll(async () => image.evaluate((el) => (el as HTMLImageElement).naturalWidth))
      .toBeGreaterThan(0);

    await expect(page.locator(SYNC_STATUS)).toHaveText(/已保存 · 版本 \d+/, {
      timeout: 10000,
    });
  });
});
