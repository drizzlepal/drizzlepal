const { chromium } = require("@playwright/test");

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 } });
  const errors = [];
  page.on("console", (m) => {
    if (m.type() === "error") errors.push(m.text());
  });
  page.on("pageerror", (e) => errors.push("pageerror: " + e.message));

  for (const slug of ["navbar", "mobile-navbar"]) {
    await page.goto(`http://127.0.0.1:3001/${slug}`, { waitUntil: "networkidle" });
    await page.waitForTimeout(500);
    const navCount = await page
      .locator('[data-slot="navbar"], [data-slot="mobile-navbar"]')
      .count();
    const bodyText = await page.locator("body").innerText();
    console.log(`[${slug}] nav count: ${navCount}`);
    console.log(`[${slug}] has heading: ${bodyText.includes("基础用法")}`);
    console.log(`[${slug}] has '属性': ${bodyText.includes("属性")}`);
    await page.screenshot({ path: `/tmp/opencode/ui-docs-${slug}.png`, fullPage: false });
  }

  console.log("CONSOLE ERRORS:", errors.length ? errors : "none");
  await browser.close();
})().catch((e) => {
  console.error("FATAL", e);
  process.exit(1);
});
