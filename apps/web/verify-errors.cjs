const { chromium } = require("@playwright/test");

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage();
  const errors = [];
  page.on("console", (m) => {
    if (m.type() === "error") errors.push(m.text());
  });
  page.on("pageerror", (e) => errors.push("pageerror: " + e.message));

  for (const slug of ["dialog", "drawer", "navbar", "mobile-navbar", "select", "tooltip"]) {
    await page.goto(`http://127.0.0.1:3001/${slug}`, { waitUntil: "networkidle" });
    await page.waitForTimeout(400);
    // open the dialog/drawer to exercise the trigger
    if (slug === "dialog" || slug === "drawer") {
      const trig = page.locator('button:has-text("打开对话框"), button:has-text("打开抽屉")').first();
      if (await trig.count()) await trig.click();
      await page.waitForTimeout(300);
      await page.keyboard.press("Escape");
      await page.waitForTimeout(200);
    }
    console.log(`[${slug}] errors so far: ${errors.length}`);
  }
  console.log("CONSOLE ERRORS:", errors.length ? errors : "none");
  await browser.close();
})().catch((e) => {
  console.error("FATAL", e);
  process.exit(1);
});
