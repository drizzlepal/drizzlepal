import path from "node:path"
import process from "node:process"
import { fileURLToPath } from "node:url"

/** @type {import('next').NextConfig} */

const __filename = fileURLToPath(import.meta.url)
const __dirname = path.dirname(__filename)
const workspaceRoot = path.resolve(__dirname, "../..")

const nextConfig = {
  transpilePackages: ["@workspace/ui"],
  output: "standalone",
  env: {
    NEXT_PUBLIC_GATEWAY_BASE_URL:
      process.env.GATEWAY_BASE_URL ||
      process.env.NEXT_PUBLIC_GATEWAY_BASE_URL ||
      "http://127.0.0.1:9005",
  },
  allowedDevOrigins: ["127.0.0.1", "localhost","drizzlepal.space"],
  // flowgram.ai's PlaygroundReactProvider does side-effectful work (container
  // creation + inversify module loading) inside useMemo factories, which is not
  // idempotent. React StrictMode's dev-only double-invocation loads every
  // ContainerModule twice into the same container and crashes with
  // "Ambiguous match found for serviceIdentifier: FlowRendererRegistry".
  reactStrictMode: false,
  // Cache Components：开启后 Next.js 用 React <Activity> 在客户端导航时隐藏而非卸载
  // 上一页，实现类似 keep-alive 的整页状态保持（表单草稿、滚动位置、展开面板等）。
  // 同时把 PPR（静态外壳 + 动态流式）作为默认渲染方式。
  cacheComponents: true,
  turbopack: {
    root: workspaceRoot,
  },
  experimental: {
    // 所有 API 请求都先经过 proxy.ts 再交给 Route Handler 转发；Next.js 16 在
    // proxy 中会为请求体做缓冲，默认 10MB 会截断大文件上传，这里对齐后端上限。
    proxyClientMaxBodySize: "512mb",
  },
  async redirects() {
    return [
      {
        source: "/auth",
        destination: "/auth/users",
        permanent: false,
      },
    ];
  },
}

export default nextConfig
