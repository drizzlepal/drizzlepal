# DrizzlePal Infrastructure

本地开发环境编排：每服务一个扁平 `docker/developments/<name>.yml` Compose 文件，host 网络（无 ports 映射），端口/密码集中在一个 `.env`。工程规范详见 [AGENTS.md](AGENTS.md)。

## 服务一览

| 服务 | Compose | 关键端口 |
|------|---------|---------|
| Redis 6.2 / 7.2 集群 | `redis-6.2-cluster.yml` / `redis-7.2-cluster.yml` | 16379-16384 / 17379-17384 |
| Redis Insight | `redis-insight.yml` | 18080 |
| PostgreSQL 18 集群（Patroni + HAProxy） | `postgres-18-cluster.yml` / `postgres-18-ha.yml` | 15432-15434 / 读写 15450 |
| Redis 7.2 单机 | `redis-7.2-standalone.yml` | 18079 |
| 后端单体 | `backend-bootstrap.yml` | 9005 |
| 后端微服务 | `backend-gateway.yml` / `backend-auth.yml` / `backend-tag.yml` / `backend-schedule.yml` / `backend-content.yml` / `backend-workflow.yml` / `backend-medgo-staffing.yml` / `backend-medgo-shift.yml` / `backend-medgo-registration.yml` | 9000-9999 |
| 前端应用部署（nginx 镜像） | `frontend-apps.yml` | 前端端口 |
| MySQL 8.0 MGR | `mysql-8.0-mgr.yml` | 13306 |
| Elasticsearch 8.15 | `elasticsearch-8.15.yml` | 19200-19202 |
| Nacos 3.1 集群 / 免鉴权单机 | `nacos-3.1-cluster.yml` / `nacos-without-auth.yml` | 18840-18842 |
| Kafka 集群 / Kafka UI | `kafka-cluster.yml` / `kafka-ui.yml` | 29092-29097 / 18083 |
| MinIO 集群 | `minio-cluster.yml` | 19000-19005 |
| etcd 3.5 | `etcd-3.5.yml` | 12379-12383 |
| ZooKeeper 3.9 集群 / 单机 | `zookeeper-3.9-cluster.yml` / `zookeeper-3.9-standalone.yml` | 12801-12803 / 12800 |
| Nexus3（Maven 私服） | `nexus3.yml` | 18081 |
| Gitea（代码托管） | `gitea.yml` | 13000-13001 |
| Jenkins（CI/CD） | `jenkins.yml` | 18082 |
| SonarQube | `sonarqube.yml` | 19900 |

## 常用命令

```bash
# 启动单个 / 全部服务（--env-file 自动带上）
bash docker/scripts/dev.sh up nacos-without-auth
bash docker/scripts/dev.sh up-all

# 其它：down-all / ps / config（渲染校验）
bash docker/scripts/dev.sh config redis-7.2-cluster

# Redis 集群初始化（容器起来后额外执行）
bash docker/scripts/redis-cluster-init.sh 7.2
```

## 约定

- 所有端口集中定义在 `docker/developments/.env`（10000-39999），`check-ports.sh` 校验
- 服务配置/初始化脚本放 `docker/developments/<service>/` 子目录；运行数据在 `data/`（已 gitignore）
- 镜像选择：`ghcr.io/*`、`docker.elastic.co/*`、`docker.gitea.com/*` 优先，`docker.xuanyuan.me` 命名空间镜像不可用
- 开发环境验证方式：`dev.sh config <name>` 渲染校验 → `up -d` → 容器健康检查
