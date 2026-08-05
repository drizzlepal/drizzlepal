const { chromium } = require("@playwright/test");

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 } });
  const errors = [];
  page.on("console", (m) => {
    if (m.type() === "error") errors.push(m.text());
  });
  page.on("pageerror", (e) => errors.push("pageerror: " + e.message));

  // NavBar controlled demo: click 日程 -> active moves, text updates
  await page.goto("http://127.0.0.1:3001/navbar", { waitUntil: "networkidle" });
  await page.waitForTimeout(500);
  const demo = page.locator(".playground").first();
  const buttons = demo.locator("button");
  const names = await buttons.allTextContents();
  console.log("navbar demo buttons:", JSON.stringify(names));
  // second demo block = controlled
  const controlled = page.locator(".playground").nth(1);
  await controlled.locator("button", { hasText: "日程" }).click();
  await page.waitForTimeout(200);
  const text = await controlled.locator("p").innerText();
  console.log("after click text:", text);
  const activeInControlled = await controlled
    .locator('[data-active="true"]')
    .allTextContents();
  console.log("active items in controlled:", JSON.stringify(activeInControlled));
  const activeGlobal = await page.locator('[data-active="true"]').count();
  console.log("total data-active=true on page:", activeGlobal);

  // MobileNavBar: click 消息 in first demo
  await page.goto("http://127.0.0.1:3001/mobile-navbar", { waitUntil: "networkidle" });
  await page.waitForTimeout(500);
  const mob1 = page.locator(".playground").first();
  await mob1.locator("button", { hasText: "消息" }).click();
  await page.waitForTimeout(200);
  const mobActive = await mob1.locator('[data-active="true"]').allTextContents();
  console.log("mobile active after click:", JSON.stringify(mobActive));
  const mobControlled = page.locator(".playground").nth(1);
  await mobControlled.locator("button", { hasText: "我的" }).click();
  await page.waitForTimeout(200);
  const mobText = await mobControlled.locator("p").first().innerText();
  console.log("mobile controlled text:", mobText);

  console.log("CONSOLE ERRORS:", errors.length ? errors : "none");
  await browser.close();
})().catch((e) => {
  console.error("FATAL", e);
  process.exit(1);
});
