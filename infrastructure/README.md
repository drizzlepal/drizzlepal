<div align="center">

# 🐳 DrizzlePal Infrastructure

**本地开发依赖编排 · Docker Compose · host 网络 · 端口 10000-39999**

[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)]()
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-336791?logo=postgresql&logoColor=white)]()
[![Redis](https://img.shields.io/badge/Redis-7.2-d82c20?logo=redis&logoColor=white)]()
[![Nacos](https://img.shields.io/badge/Nacos-3.1-2f9e44)]()
[![ZooKeeper](https://img.shields.io/badge/ZooKeeper-3.9-4a9e4a)]()

</div>

> 工程规范详见根目录 [AGENTS.md](../AGENTS.md)。

---

## 📖 目录

- [设计原则](#-设计原则)
- [服务一览](#-服务一览)
- [网络与端口](#-网络与端口)
- [常用命令](#-常用命令)
- [约定](#-约定)

---

## 🎯 设计原则

- **每服务一个扁平 Compose 文件**：`docker/developments/<name>.yml`。
- **host 网络模式**：容器直接使用宿主端口，无 `ports` 映射。
- **端口集中管理**：全部落在 `docker/developments/.env`（10000-39999），`check-ports.sh` 校验唯一性。
- **数据持久化**：运行数据在 `data/`（已 gitignore）。
- **模板预渲染**：`dev.sh` 会把 `.tpl` 渲染成实际配置（Compose 不展开挂载文件内的 `${VAR}`）。

---

## 📋 服务一览

| 服务 | Compose | 关键端口 |
|------|---------|---------|
| Redis 6.2 / 7.2 集群 | `redis-6.2-cluster.yml` / `redis-7.2-cluster.yml` | 16379-16384 / 17379-17384 |
| Redis 7.2 单机 | `redis-7.2-standalone.yml` | 18079 |
| Redis Insight | `redis-insight.yml` | 18080 |
| PostgreSQL 18 集群（Patroni + HAProxy） | `postgres-18-cluster.yml` / `postgres-18-ha.yml` | 15432-15434 / 读写 15450 |
| MySQL 8.0 MGR | `mysql-8.0-mgr.yml` | 13306-13308 |
| Elasticsearch 8.15 | `elasticsearch-8.15.yml` | 19200-19205 |
| Nacos 3.1 集群 / 免鉴权单机 | `nacos-3.1-cluster.yml` / `nacos-without-auth.yml` | 18948-18955 / 18840 |
| Kafka 集群 / Kafka UI | `kafka-cluster.yml` / `kafka-ui.yml` | 29092-29097 / 18083 |
| Flink 1.19 Session 集群（JobManager + TaskManager） | `flink-cluster.yml` | 18086 (REST/UI) / 18087 (RPC) |
| DolphinScheduler 3.2.0 单机（Master/Worker/API/Alert/PostgreSQL） | `dolphinscheduler.yml` | 12345 (API) / 12346 (UI) / 15461 (PG) |
| RocketMQ 5.3 集群 | `rocketmq.yml` | 9876 / 29009-29015 |
| MinIO 集群 | `minio-cluster.yml` | 19000-19005 |
| etcd 3.5 | `etcd-3.5.yml` | 12379-12391 |
| ZooKeeper 3.9 集群 / 单机 | `zookeeper-3.9-cluster.yml` / `zookeeper-3.9-standalone.yml` | 12801-12803 / 12800 |
| Nexus3（Maven 私服） | `nexus3.yml` | 18081 / 18082 |
| Gitea（代码托管） | `gitea.yml` | 13080 / 13022 |
| Jenkins（CI/CD） | `jenkins.yml` | 18880 / 18890 |
| SonarQube | `sonarqube.yml` | 18090 |
| 后端单体 | `backend-bootstrap.yml` | 9005 |
| 后端微服务 | `backend-<svc>.yml` | 9000-9999 |
| 前端应用 | `frontend-web.yml` / `frontend-ui-docs.yml` / `frontend-med-go.yml` | 13000-13011 |

---

## 🌐 网络与端口

```mermaid
flowchart TB
    subgraph Host["宿主机（host 网络）"]
        subgraph Ports["端口段 10000-39999"]
            P1["12379-12391 etcd"]
            P2["12800-12823 ZooKeeper"]
            P3["13306-13308 MySQL"]
            P4["15432-15460 PostgreSQL"]
            P5["16379-17384 Redis"]
            P6["18079-18090 单机/工具"]
            P7["18840-18955 Nacos"]
            P8["19000-19305 MinIO/ES"]
            P9["29009-29097 Kafka/RocketMQ"]
            P10["12345-12346/15461 DolphinScheduler"]
        end
        BE["后端 9000-9999"]
    end

    subgraph Compose["docker/developments/*.yml"]
        C1["redis-7.2-cluster"]
        C2["postgres-18-ha"]
        C3["nacos-3.1-cluster"]
        C4["zookeeper-3.9-cluster"]
        C5["kafka-cluster"]
        C6["flink-cluster"]
        C7["dolphinscheduler"]
    end

    C1 --> P5
    C2 --> P4
    C3 --> P7
    C4 --> P2
    C5 --> P9
    C6 --> P6
    C7 --> P10
    BE --> P6
```

> 端口分配原则：中间件集中在 12000-19999，前端/工具在 13000/18000 段，后端在 9000-9999，互不重叠。

---

## 🛠️ 常用命令

两个脚本，别混淆：

- `scripts/infra.sh`（仓库根）：**守卫式、agent 安全**通道。子命令 `ps [filter]`、`status <c>`、`logs <c> [n]`、`restart|start|stop <c…>`、`exec <c> <cmd…>`（只读白名单）、`compose-up <file.yml…>`、`compose-restart`、`compose-down <…> confirm`。脚本强制红线：无 `docker rm/rmi/prune/volume`、无 `-f/--force`、exec 无写命令。
- `infrastructure/docker/scripts/dev.sh`：**开发者循环**——`up [svc]`、`down`、`ps`、`config [svc]`（渲染校验）、`logs`、`up-all`、`down-all`。服务名 = `developments/` 下 yml 的基名。

```bash
# 守卫式启动
bash scripts/infra.sh compose-up nacos-without-auth

# 开发者循环
bash infrastructure/docker/scripts/dev.sh up redis-7.2-cluster
bash infrastructure/docker/scripts/dev.sh config postgres-18-ha   # 渲染校验
bash infrastructure/docker/scripts/dev.sh up-all
bash infrastructure/docker/scripts/dev.sh down-all

# Redis 集群初始化（容器起来后额外执行）
bash infrastructure/docker/scripts/redis-cluster-init.sh 7.2

# Flink 1.19 Session 集群（JobManager + TaskManager）
bash infrastructure/docker/scripts/dev.sh up flink-cluster
curl -s http://127.0.0.1:18086/overview          # JobManager REST / Web UI

# DolphinScheduler 3.2.0 单机（Master/Worker/API/Alert/PostgreSQL）
bash infrastructure/docker/scripts/dev.sh up dolphinscheduler
curl -s http://127.0.0.1:12345/dolphinscheduler/actuator/health  # API 健康检查
# 访问 Web UI：http://127.0.0.1:12346 (默认用户: admin, 密码: dolphinscheduler123)
# PostgreSQL 元数据库：jdbc:postgresql://127.0.0.1:15461/dolphinscheduler (用户: dolphinscheduler, 密码: DevDolphin@123456)
```

> **Gotcha**：`dev.sh` 会预渲染模板（`postgres/18-ha/haproxy.cfg.tpl`、`keepalived.conf.tpl`、`mysql/8.0-mgr/proxysql.cnf.tpl`、`nexus3/nexus.properties.tpl`）——这些服务必须通过 `dev.sh` 启动，不能用裸 `docker compose`。`dev.sh` 还会按当前默认路由导出运行时主机 env（`MINIO_HOST_IP`、`KEEPALIVED_IFACE`、`POSTGRES18_HA_VIRTUAL_IP`），WSL 换网段后避免 MinIO grid / keepalived VIP 失效。

---

## 📌 约定

- 所有端口集中定义在 `docker/developments/.env`（10000-39999），`check-ports.sh` 校验。
- 服务配置/初始化脚本放 `docker/developments/<service>/` 子目录；运行数据在 `data/`（已 gitignore）。
- 镜像选择：`ghcr.io/*`、`docker.elastic.co/*`、`docker.gitea.com/*` 优先，`docker.xuanyuan.me` 命名空间镜像不可用。
- 开发环境验证方式：`dev.sh config <name>` 渲染校验 → `up -d` → 容器健康检查。

<div align="center">

[⬆ 返回根 README](../README.md)

</div>