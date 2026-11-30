# PI Agent Standalone（Nuxt 3 SSR）

独立运行的 PI Agent 文件工作区智能体。浏览器界面采用 Nuxt 3 服务端渲染（`app.vue` + `components/TreeNode.vue`），管理接口由 Nitro server routes 提供，PI Agent 工具在服务端执行；不依赖 Next.js、数据库或其他后端服务。

## 功能

- 运行时系统文件树：`GET /api/tree?path=<绝对路径>&depth=0..4`（留空从用户主目录开始，自动跳过 node_modules/.git 等大目录）。
- 工作空间选择：`GET/POST /api/workspace`，传入 `{ "path": "<目录>" }`。
- 文件查看/修改：`GET /api/file?path=...`、`PUT /api/file` 传 `{ "path": "...", "content": "..." }`。
- 对话与工具：`POST /api/chat` 传 `{ "message": "..." }`，SSE 事件为 `delta`、`tool_call`、`tool_result`、`done`、`error`。工具包括 `list_directory`、`read_file`、`write_file`，全部限定在工作空间内（含符号链接逃逸检查）。
- 其他：`GET /api/health`、`GET /api/config`、`PUT /api/config`、`GET /api/state`、`GET /api/tools`、`POST /api/reset`。

## 开发 / 运行

```bash
pnpm install
pnpm dev            # Nuxt dev server，端口 9300
pnpm build          # 生成 .output（Nitro node-server，服务端单文件）
pnpm start          # node .output/server/index.mjs
```

浏览器打开 `http://127.0.0.1:9300/`；首屏由服务端渲染，随后由 Vue 接管交互。

## 多平台打包

```bash
pnpm build
pnpm package                       # 生成全部目标
python3 scripts/package-cross.py   # 也可单独指定：linux-x64 darwin-x64 darwin-arm64 win-x64
```

`scripts/package-cross.py` 从 npmmirror 的 Node 镜像下载对应平台的官方 Node 22 运行时（可用 `PI_NODE_MIRROR` 覆盖为 nodejs.org 等镜像），与 Nitro 的 `.output`（server + public）和启动脚本一起打成发布包，输出到 `binaries/`：

- `pi-agent-linux-x64.tar.gz`（内含 `start.sh`）
- `pi-agent-darwin-x64.tar.gz`（内含 `start.sh`）
- `pi-agent-darwin-arm64.tar.gz`（内含 `start.sh`）
- `pi-agent-win-x64.zip`（内含 `start.bat`）

解压后运行 `start.sh` / `start.bat` 即可，目标机不需要预装 Node.js。Linux 包已实测：SSR 页面、静态资源、`/api/health` 和工具写入文件链路均正常。

## 配置

界面右上角「模型配置」填写 OpenRouter API Key、模型 ID、Base URL。API Key 写入本地配置文件（权限 0600），接口只返回脱敏值；输入框留空表示不修改（要清空请填 `__CLEAR__`）。

环境变量：

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `OPENROUTER_API_KEY` | 模型提供商密钥，优先于配置文件 | 无 |
| `PI_AGENT_HOME` | 配置文件目录 | `~/.pi-agent` |
| `PORT` | 监听端口 | `9300` |
| `NITRO_HOST` | 监听地址 | `0.0.0.0` |

默认模型 `openai/gpt-4o-mini`，默认 Base URL `https://openrouter.ai/api/v1`。不在内置目录中的模型 ID 会以 OpenAI 兼容协议透传。修改模型、Base URL 或工作空间会重建 Agent 并清空会话。

## 安全说明

文件读写接口按工作空间做路径收敛与 realpath 逃逸检查，模型工具同样受限；但管理 API 本身没有鉴权，默认只应在本地或受信任网络内使用，公网部署需前置网关鉴权。
