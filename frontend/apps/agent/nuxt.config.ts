export default defineNuxtConfig({
  compatibilityDate: "2026-01-01",
  ssr: true,
  devtools: { enabled: false },
  nitro: {
    preset: "node-server",
    inlineDynamicImports: true,
  },
  css: ["~/assets/style.css"],
  app: {
    head: {
      title: "PI 文件智能体",
      meta: [{ name: "viewport", content: "width=device-width, initial-scale=1" }],
    },
  },
});
