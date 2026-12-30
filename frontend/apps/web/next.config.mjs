import path from "node:path"
import process from "node:process"
import { fileURLToPath } from "node:url"

/** @type {import('next').NextConfig} */

const __filename = fileURLToPath(import.meta.url)
const __dirname = path.dirname(__filename)
const workspaceRoot = path.resolve(__dirname, "../..")

const GATEWAY_BASE_URL = process.env.GATEWAY_BASE_URL || process.env.NEXT_PUBLIC_GATEWAY_BASE_URL || "http://127.0.0.1:9005"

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
    // 系统备份 zip（数据导出包）经 Server Action 传输，默认 1MB 会 413
    serverActions: {
      bodySizeLimit: "50mb",
    },
  },
  async rewrites() {
    return [
      {
        source: "/api/canvases/:path*",
        destination: `${GATEWAY_BASE_URL}/api/canvases/:path*`,
      },
      {
        source: "/api/crypto/:path*",
        destination: `${GATEWAY_BASE_URL}/api/crypto/:path*`,
      },
      {
        source: "/api/resources/:path*",
        destination: `${GATEWAY_BASE_URL}/auth/resources/:path*`,
      },
      {
        source: "/api/permissions/:path*",
        destination: `${GATEWAY_BASE_URL}/auth/permissions/:path*`,
      },
      {
        source: "/api/roles/:path*",
        destination: `${GATEWAY_BASE_URL}/auth/roles/:path*`,
      },
      {
        source: "/api/users/:path*",
        destination: `${GATEWAY_BASE_URL}/auth/users/:path*`,
      },
      {
        source: "/api/auth/:path*",
        destination: `${GATEWAY_BASE_URL}/api/auth/:path*`,
      },
      {
        // 站内静态资源口径：内容附件（文章配图等）经公开可读直链端点供浏览器 <img> 引用
        source: "/api/contents/:path*",
        destination: `${GATEWAY_BASE_URL}/api/contents/:path*`,
      },
      {
        source: "/api/admin/:path*",
        destination: `${GATEWAY_BASE_URL}/api/admin/:path*`,
      },
      {
        source: "/api/tags/:path*",
        destination: `${GATEWAY_BASE_URL}/tag/:path*`,
      },
      {
        source: "/api/tag-categories/:path*",
        destination: `${GATEWAY_BASE_URL}/tag/categories/:path*`,
      },
      {
        source: "/api/settings/:path*",
        destination: `${GATEWAY_BASE_URL}/auth/settings/:path*`,
      },
      {
        source: "/api/documents/:path*",
        destination: `${GATEWAY_BASE_URL}/content/documents/:path*`,
      },
      {
        source: "/api/task-center/:path*",
        destination: `${GATEWAY_BASE_URL}/api/admin/task-center/:path*`,
      },
      {
        source: "/api/files/:path*",
        destination: `${GATEWAY_BASE_URL}/content/files/:path*`,
      },
      {
        source: "/api/attachments/:path*",
        destination: `${GATEWAY_BASE_URL}/content/attachments/:path*`,
      },
      {
        source: "/tool/:path*",
        destination: `${GATEWAY_BASE_URL}/tool/:path*`,
      },
      {
        source: "/api/tools/:path*",
        destination: `${GATEWAY_BASE_URL}/api/tools/:path*`,
      },
    ];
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
