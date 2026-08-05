const { chromium } = require("@playwright/test");

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 } });
  await page.goto("http://127.0.0.1:3001/mobile-navbar", { waitUntil: "networkidle" });
  await page.waitForTimeout(600);
  const data = await page.evaluate(() => {
    const bars = [...document.querySelectorAll("[data-slot=mobile-navbar]")];
    return bars.map((b) => {
      const r = b.getBoundingClientRect();
      const parent = b.parentElement.getBoundingClientRect();
      return { w: Math.round(r.width), parentW: Math.round(parent.width) };
    });
  });
  console.log(JSON.stringify(data));
  await browser.close();
})().catch((e) => {
  console.error("FATAL", e);
  process.exit(1);
});
