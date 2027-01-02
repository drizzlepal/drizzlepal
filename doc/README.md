<div align="center">

# 📚 DrizzlePal Docs

**需求 · 领域建模 · CDC · 内容归档 · 追踪日志**

</div>

> 本目录汇总跨子模块的设计与需求文档。工程约定见根目录 [AGENTS.md](../AGENTS.md)。

---

## 🗂️ 文档索引

| 目录 | 内容 |
|------|------|
| [`overview/`](overview/) | 站长大屏 / IP 地域统计离线化等 —— 需求分析、验收目标、测试验收 |
| [`message/`](message/) | 消息中心（站内信 + 评论）需求建模：现状分析、业务域建模、API 建模、数据模型、前端组件模型、需求缺口 |
| [`cdc/`](cdc/) | CDC 同步服务（PostgreSQL → Debezium → RocketMQ → MySQL）架构与验证 |
| [`tracing/`](tracing/) | 前后端全链路追踪日志设计：MDC / Filter 链、前端三通道透传、浏览器指纹、排障记录 |
| [`content/`](content/) | 内容中心内容总集（归档内容，一篇一主题） |

---

## 🧭 阅读建议

```mermaid
flowchart LR
    O["overview<br/>需求/验收"] --> M["message<br/>领域建模"]
    M --> C["cdc<br/>数据同步"]
    M --> CT["content<br/>内容归档"]
```

- 想了解 **某个业务域如何建模** → 看 `message/`（含 API / 数据 / 前端组件模型）。
- 想了解 **跨库数据如何同步** → 看 `cdc/`（与 `backend/cdc-sync/` 模块对应）。
- 想了解 **追踪日志链路如何设计与排障** → 看 `tracing/`（与 `commons/logging`、`commons/gateway`、`apps/web` 对应）。
- 想了解 **某次需求的来龙去脉** → 看 `overview/`。

<div align="center">

[⬆ 返回根 README](../README.md)

</div>