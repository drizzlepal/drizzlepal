<div align="center">

# 🐍 DrizzlePal Agentic

**轻量 OpenAI 兼容聊天客户端 · 同步 / 异步 / 流式**

[![Python](https://img.shields.io/badge/Python-3.14+-3776AB?logo=python&logoColor=white)]()
[![uv](https://img.shields.io/badge/uv-managed-de5a3e)]()
[![pytest](https://img.shields.io/badge/pytest-9.x-0a9edc)]()
[![OpenAI](https://img.shields.io/badge/OpenAI-compatible-412991?logo=openai&logoColor=white)]()

</div>

> 工程规范详见根目录 [AGENTS.md](../AGENTS.md)。

---

## 📖 目录

- [定位](#-定位)
- [架构](#-架构)
- [目录结构](#-目录结构)
- [快速开始](#-快速开始)
- [测试](#-测试)
- [配置项](#-配置项)

---

## 🎯 定位

`agentic` 是一个 **零业务耦合** 的 Python 包，对 OpenAI Chat Completions 协议做了一层轻封装：

- 提供同步 `ChatClient` 与异步 `AsyncOpenAI` 双通道；
- 支持普通与 **流式（streaming）** 返回；
- 用 `pydantic` 定义请求/响应模型，剥离原始 JSON；
- 通过 `OPENAI_BASE_URL` 可指向任意兼容服务（DeepSeek / 本地 vLLM / 公司网关…）。

---

## 🏗️ 架构

```mermaid
flowchart LR
    U["调用方代码"] --> C["ChatClient<br/>同步"]
    U --> AC["AsyncOpenAI<br/>异步"]
    C --> M["models.py<br/>pydantic 模型"]
    AC --> M
    C --> O["OpenAI SDK"]
    AC --> O
    O --> EP["OpenAI 兼容端点<br/>OPENAI_BASE_URL"]
    O -. stream .-> ST["StreamChunk<br/>流式增量"]
```

- `client.py`：请求归一化（`str` / `dict` / `ChatMessage`）、参数构建、同步/异步/流式调用。
- `models.py`：`ChatMessage`、`ChatResponse`、`StreamChunk` 等数据模型。
- `__init__.py`：对外导出 `ChatClient` 与模型。

---

## 🗂️ 目录结构

```
agentic/
├── src/agentic/
│   ├── __init__.py     # 导出 ChatClient 与模型
│   ├── client.py       # 同步/异步/流式客户端
│   └── models.py       # pydantic 请求/响应模型
├── tests/
│   ├── test_client.py          # 单元测试
│   └── integration/            # 集成测试（需 API Key）
├── pyproject.toml              # 依赖与入口（agentic = "agentic:main"）
├── pytest.ini                  # asyncio_mode=auto, integration 标记
└── uv.lock
```

---

## 🚀 快速开始

```bash
# 安装依赖（含 dev）
uv sync --dev

# 设置端点与密钥（默认 https://api.openai.com/v1）
export OPENAI_BASE_URL="https://api.openai.com/v1"
export OPENAI_API_KEY="sk-..."
export OPENAI_MODEL="gpt-4o-mini"
```

```python
from agentic import ChatClient

client = ChatClient()
resp = client.chat("用一句话介绍六边形架构")
print(resp.choices[0].message["content"])

# 流式
for chunk in client.stream("写一首关于微服务的短诗"):
    print(chunk.delta, end="")
```

---

## 🧪 测试

```bash
# 单元测试（默认，不需要网络）
uv run pytest -v -m "not integration"

# 集成测试（需设置 INTEGRATION_API_KEY 或 OPENAI_API_KEY 才运行）
uv run pytest -v -m integration
```

- `pytest.ini` 设置 `asyncio_mode = auto`，异步用例无需显式装饰。
- `integration` 标记用于隔离真实网络调用，默认被 `-m "not integration"` 排除。

---

## ⚙️ 配置项

| 环境变量 | 默认值 | 说明 |
|----------|--------|------|
| `OPENAI_BASE_URL` | `https://api.openai.com/v1` | 兼容端点 |
| `OPENAI_API_KEY` | `EMPTY` | 访问密钥 |
| `OPENAI_MODEL` | `gpt-4o-mini` | 默认模型 |

> 也可在 `ChatClient(base_url=..., api_key=..., model=...)` 构造时显式覆盖。

<div align="center">

[⬆ 返回根 README](../README.md)

</div>