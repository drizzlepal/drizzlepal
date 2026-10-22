---
name: docker
description: Operate this repo's Docker compose dev clusters — dev.sh commands, host-network model, .env as single source of truth plus runtime host-IP auto-detection, template rendering, actual restart policies, per-service health checks, one-time init scripts, image/disk management, and known failure modes (MinIO grid, keepalived VIP, ES exit 78/36, orphan containers). Also covers the one-command restore of the frontend/backend dev infrastructure after a host reboot (PG-HA / Redis 7.2 / MinIO / ES / Nacos / Kafka) with per-service verification. Use when the user mentions docker, compose, 容器, 起服务, 拉起, 停容器, 重启后恢复, 前后端基础设施, dev.sh, cluster, 集群, prune, 镜像清理, health check, 健康检查, or asks to start/stop/verify infrastructure services.
---

# Docker 操作（本仓库）

> 配置模型、端口表、硬规则的**权威文档是 `infrastructure/AGENTS.md`**。本 skill 补它没写的实操细节、本会话实测出来的坑，以及**它已经过期的几处**（见 §7）。

## 〇、重启后一键恢复前后端所需基础设施（实测配方）

> 触发场景：宿主/WSL 重启后容器大面积 `Exited (255)`（守护进程停止带走的，不是崩溃），需要把跑前后端联调/部署的最小基础设施拉起来。

前后端**真正需要**的基础设施（6 组，`developments/` 下的扁平 compose）：

| 服务 | compose 文件 | 关键端口 | 被谁用 |
|---|---|---|---|
| PostgreSQL 18 HA | `postgres-18-ha.yml` | RW `15450` / RO `15451`（VIP `192.168.x.200`） | 后端全部域（`backend/.env` 的 `POSTGRES_*_JDBC_URL`） |
| Redis 7.2 集群 | `redis-7.2-cluster.yml` | `17379-17384` | 后端缓存（`REDIS_7_2_ADDRS`） |
| MinIO 集群 | `minio-cluster.yml` | `19000-19005` | 后端对象存储（`MINIO_ENDPOINT`） |
| Elasticsearch 8.15 | `elasticsearch-8.15.yml` | `19200-19205` | 后端内容检索 |
| Nacos 3.1 集群 | `nacos-3.1-cluster.yml` | `18948/18951/18954` | 微服务注册/配置（单体 monolith 不依赖，但 dev 栈常驻） |
| Kafka 集群 | `kafka-cluster.yml` | `29092/29094/29096` | 后端事件总线 |

更推荐使用封装好的一键脚本（自动按依赖顺序拉起 + 健康检查，包含在 `scripts/` 下）：

```bash
bash infrastructure/docker/scripts/infra-up.sh up      # 启动全部后端基础设施并做健康检查
bash infrastructure/docker/scripts/infra-up.sh down    # 停止全部后端基础设施
bash infrastructure/docker/scripts/infra-up.sh ps      # 查看基础设施容器状态
bash infrastructure/docker/scripts/infra-up.sh health  # 基础设施健康检查（PG/Redis/MinIO/ES/Nacos/Kafka）
bash infrastructure/docker/scripts/infra-up.sh redis-init  # 初始化 Redis 集群（首次启动后执行一次）
```

该脚本内部依然调用 `dev.sh up <name>`，只是把 6 组服务的启动顺序与健康检查封装了一遍，避免手工逐个 `up` 与逐项 `curl` 验证。

> **不要用 `dev.sh up-all`**：它会把 `developments/*.yml` 里的 `backend-*.yml`/`frontend-*.yml` 也一起起来，导致 `drizzlepal-backend-bootstrap` 与 `gateway` 抢 9005、`auth` 与 `auth-shift` 冲突等。**应用容器必须按形态单独起**（见 §五、§十.5）。

> **不要用 `dev.sh up-all`**：它会把 `developments/*.yml` 里的 `backend-*.yml`/`frontend-*.yml` 也一起起来，导致 `drizzlepal-backend-bootstrap` 与 `gateway` 抢 9005、`auth` 与 `auth-shift` 冲突等。**应用容器必须按形态单独起**（见 §五、§十.5）。

拉起后**逐项验证并报告**（不要 `sleep` 死等；ES/Nacos 需要时间，按下表轮询）：

```bash
cd infrastructure/docker/developments
docker ps --format "{{.Names}}\t{{.Status}}" | grep -E "dev-|drizzlepal-"

ip -4 addr show | grep "inet 192.168.1.200"                      # PG HA VIP 必须先绑上
# 宿主通常没有 psql，借 PG 容器执行；15450 是 haproxy RW
docker exec dev-pg18-ha-node1 psql "host=127.0.0.1 port=15450 user=devuser dbname=postgres" -tAc "select 'pg_ok';"
docker exec dev-redis72-node1 redis-cli -p 17379 -a 'DevRedis@123456' --no-auth-warning cluster info | grep -E "cluster_state|cluster_size"  # 期望 ok / 3
for p in 19000 19001 19002 19003 19004 19005; do curl -s -o /dev/null -w "minio:$p=%{http_code}\n" http://127.0.0.1:$p/minio/health/cluster; done   # 期望 6×200
curl -s http://127.0.0.1:19200/_cluster/health                    # 期望 green / 6 nodes / unassigned 0
for p in 18948 18951 18954; do curl -s -o /dev/null -w "nacos:$p=%{http_code}\n" http://127.0.0.1:$p/nacos/; done   # 期望 3×200
for p in 29092 29094 29096; do timeout 2 bash -c "exec 3<>/dev/tcp/127.0.0.1/$p" && echo "kafka:$p=ok"; done
```

实测耗时（换网段冷启动）：PG/Redis/Kafka/MinIO 秒级就绪；**ES `green` 约 55s；Nacos API 返回 200 约 90s**。所以先看容器在不在，再轮询端口，别盲等固定秒数。

配套要点：

- Redis 7.2 集群状态持久化在 `data/redis72/*/nodes.conf`，重启后通常自动 `cluster_state:ok`；**只有** `clusterdown`/`fail` 时才需要 `bash scripts/redis-cluster-init.sh 7.2` 重建。
- 跑微服务/网关形态时 Nacos 必须先就绪（3.x 首次启动慢，看日志 `Nacos started successfully in cluster mode`）；单体 bootstrap 不注册 Nacos/Dubbo，可暂不依赖。
- `gitea`/`nexus3`/`mysql-mgr`/`sonarqube` 等属 `unless-stopped`/`always`，重启后自起，一般无需手工拉起；`etcd`/`redis6.2` 等按需用 `dev.sh up <name>` 单独起。
- ES 节点重启后若反复 `Exited (78)`，是宿主 `vm.max_map_count < 262144`——sysctl 归用户管，agent 只报告值并交出命令（§九）。

## 一、布局与入口

`infrastructure/docker/` 下三个目录：`environments/`（Vagrant，只造裸 OS）、`developments/`（**全部业务栈**）、`scripts/`（辅助脚本）。

- `developments/` 下是 **33 个扁平的 `<service>.yml`**，一个文件一组服务，**全部 `network_mode: host`**
- **没有自定义 network、没有 `ports:` 映射、没有跨文件 `depends_on`** → 没有容器名 DNS 解析，一切走 `127.0.0.1`
- 支撑文件（模板、sidecar 配置）放 `developments/<service>/` 子目录，**compose 文件本身保持扁平**

统一入口 `infrastructure/docker/scripts/dev.sh`：

```bash
bash docker/scripts/dev.sh                 # 交互模式：先选服务再选操作
bash docker/scripts/dev.sh up <name>       # <name> = developments/<name>.yml 的基名
bash docker/scripts/dev.sh down <name>
bash docker/scripts/dev.sh ps [name]
bash docker/scripts/dev.sh config [name]   # 渲染校验
bash docker/scripts/dev.sh logs <name>     # logs -f --tail 100
bash docker/scripts/dev.sh up-all|down-all
```

辅助脚本：`check-ports.sh`（校验所有 `*PORT*` 在 10000-39999）、`redis-cluster-init.sh {6.2|7.2}`、`nexus3-init.sh`、`nexus-docker-init.sh`、`nexus3-clean.sh`。

## 二、`.env` 模型：单一来源 + 运行时自动探测

所有端口、密码、IP 都集中在 `developments/.env`，**compose 里绝不硬编码**。

### 关键机制：`.env` 里的 IP 是"某次网络的快照"

WSL 重启换网段后（`192.168.0.102 → 192.168.1.11`、`eth0 → eth2`），快照过期会导致：

- **MinIO 全崩**：`grid: local host () not found in cluster setup`
- **keepalived 绑不上 VIP**：`Unknown interface`

所以 `dev.sh` 内置了 `export_runtime_host_env()`（`dev.sh:25`），按默认路由探测并导出三个变量，`.env` 只作为检测失败的兜底：

| 变量 | 来源 |
|---|---|
| `MINIO_HOST_IP` | 默认路由网卡的实绑 IP |
| `KEEPALIVED_IFACE` | 默认路由的 `dev <iface>` |
| `POSTGRES18_HA_VIRTUAL_IP` | 本网段 `.200` |

它在 `run()`（`dev.sh:50`）、`render_templates()`（`dev.sh:59`）以及 `up-all`/`down-all`（`:194/:199/:206/:211`）里被调用。

**结论：换网段后直接跑 `dev.sh` 即可，不用手改 `.env`。**

### 两个必须记住的覆盖顺序

1. **`docker compose` 中 shell 环境变量优先于 `--env-file`**（已实测）。
2. **但 `dev.sh render_templates()` 里有 `set -a; source .env`**，会把你从命令行 export 的值**覆盖回 `.env` 的值**。

所以想临时换变量（比如发版 tag），**不要通过 `dev.sh`**，直接调 compose：

```bash
cd infrastructure/docker/developments
export NEXUS3_DOCKER_PORT=$(grep -oE "^NEXUS3_DOCKER_PORT=.*" .env | cut -d= -f2)
FRONTEND_IMAGE_TAG=2.0.0 docker compose --env-file .env -f frontend-web.yml up -d
BACKEND_IMAGE_TAG=1.0.0 docker compose --env-file .env -f backend-bootstrap.yml up -d
```

**不要为此去改 `.env`**——它只是兜底快照。

## 三、模板渲染

`docker compose` **不会展开挂载文件内部的 `${VAR}`**，所以 `.tpl` 必须由 `dev.sh render_templates()` 用 `.env` 预渲染成实际配置：

- `developments/postgres/18-ha/keepalived.conf.tpl` → `keepalived.conf`
- `developments/postgres/18-ha/haproxy.cfg.tpl` → `haproxy.cfg`

渲染产物**已 gitignore**，改了 `.tpl` 必须重新 `config` 或重新 `up` 才生效。

> 历史坑：keepalived 的挂载路径曾是**死路径** `/etc/keepalived/`，而 osixia 镜像只读 `/usr/local/etc/keepalived/keepalived.conf` → 配置从未生效过、VIP 一直没绑上。改完模板要**进容器确认文件真的存在且是新内容**。

## 四、restart 策略的真实分布（实测，别猜）

```bash
docker ps -a --format "{{.Names}}" | while read c; do
  printf "%s\t%s\n" "$(docker inspect -f '{{.HostConfig.RestartPolicy.Name}}' $c)" "$c"
done | sort
```

当前 52 个容器：

| 策略 | 数量 | 谁 | 重启后 |
|---|---|---|---|
| `no` | 44 | **所有 `drizzlepal-*` 应用** + etcd/redis/nacos/minio/es/kafka/pg-ha/kafka-ui | **不自起**，须手工拉起 |
| `unless-stopped` | 7 | `dev-gitea`、`dev-mysql-mgr-node1~3`、`dev-mysql-proxysql`、`dev-sonarpg`、`dev-sonarqube` | 自起 |
| `always` | 1 | `dev-nexus3` | 自起 |

**硬规则：绝不改任何 `restart:` 策略**（`infrastructure/AGENTS.md`）。前后端应用的生命周期由人显式控制，不靠自动重启兜底。

### `Exited (255)` 的含义

容器退出码 **255 = 守护进程停止时带走的容器**，不是应用崩溃。重启后看到大面积 `Exited (255) 7 hours ago`，说明**宿主/WSL 刚重启过**，此时：

```
Exited (255) → daemon 停止   ✓ 按序拉起即可
Exited (78)  → ES 配置校验失败（vm.max_map_count 不足）  ⚠
Exited (1)   → 应用自身启动失败，看日志
```

## 五、健康检查：逐项报告，不许盲等

启动前后端前**必须**先逐项检查基础设施并**报告**，不要写 `sleep 60` 死等。

```bash
cd infrastructure/docker/developments
docker ps --format "{{.Names}}\t{{.Status}}" | grep -E "dev-|drizzlepal-"

# etcd 3 节点
for p in 12379 12380 12381; do curl -s http://127.0.0.1:$p/health; done
#   注意返回是 {"health":"true"} —— 值是字符串，grep '"health":"true"'，不是 "health":true

# PG HA（VIP 必须先绑上）
ip -4 addr show | grep "inet 192.168.1.200/32"
docker exec dev-pg18-ha-node2 psql "host=192.168.1.200 port=15450 user=devuser dbname=devdb" -tAc "select 1"

# Redis 7.2 集群（NOAUTH，需要 .env 里的 REDIS72_PASSWORD）
RP=$(grep -oE "^REDIS72_PASSWORD=.*" .env | cut -d= -f2- | tr -d '"'"'"'\r')
docker exec dev-redis72-node1 redis-cli -p 17379 -a "$RP" --no-auth-warning cluster info
#   期望 cluster_state:ok / cluster_size:3（6 节点）

# Nacos —— v1 健康接口已废弃(410)，改用 /nacos/ 是否 200 或看日志
for p in 18948 18951 18954; do curl -s -o /dev/null -w "%{http_code}\n" http://127.0.0.1:$p/nacos/; done
#   就绪日志：Nacos started successfully in cluster mode with external storage

# MinIO 6 节点
for p in 19000 19001 19002 19003 19004 19005; do
  curl -s -o /dev/null -w "%{http_code}\n" http://127.0.0.1:$p/minio/health/cluster; done   # 期望 6×200

# ES（期望 green / 6 节点 / unassigned 0）
curl -s http://127.0.0.1:19200/_cluster/health

# Kafka
for p in 29092 29094 29096; do timeout 2 bash -c "exec 3<>/dev/tcp/127.0.0.1/$p" && echo ok; done

# Sonar —— dev-sonarqube（sonarqube:lts，host 网络）：compose 无 healthcheck，status 显示 Health: n/a、无端口映射；就绪验证 curl http://127.0.0.1:18090
```

Redis 集群起完还要**额外一步建集群**（容器 up ≠ 集群 ready）：

```bash
bash docker/scripts/redis-cluster-init.sh 7.2     # 或 6.2
```

## 六、一次性初始化（只在基础设施首次起来后做，不与应用启动捆在一起）

- `redis-cluster-init.sh {6.2|7.2}` — 创建集群
- Nacos 建库 + DataId 导入 → `backend/scripts/nacos-import.sh`（幂等 upsert，group/namespace 见 `backend/.env`）
- `nexus3-init.sh` / `nexus-docker-init.sh` — 仓库与 docker connector

## 七、`infrastructure/AGENTS.md` 端口表已过期，以 `.env` + 实测为准

其 "Service ports" 表多处与 `developments/.env` 不符，**别照抄**：

| 项 | AGENTS.md 写的 | **实际（`.env`）** |
|---|---|---|
| Nacos cluster | 18840-18842 | **18948 / 18951 / 18954**（18840/18841 是 `nacos-without-auth`，18842-18844 是 console） |
| Gitea | 13000-13001 | **13080**（SSH 13022）；13000/13001 其实是前端 web/ui-docs |
| Jenkins | `jenkins.yml` / 18082 | **宿主服务，`JENKINS_WEB_PORT=18880`**；18082 是 **Nexus Docker connector**；`developments/jenkins.yml` 已不用 |
| SonarQube | 19900 | **18090**（SonarPG 15460） |
| compose 文件数 | "All 19 compose files" | **33** |

其他仍有效的部分：端口统一 `10000-39999`、`check-ports.sh` 的 `ALLOW_OUT_OF_RANGE` 例外、`docker.xuanyuan.me` 对带命名空间镜像返 403（改用 `ghcr.io/*`、`docker.elastic.co/*`、`docker.gitea.com/*`）、运行时数据在 `developments/data/` 且已 gitignore。

### 实测正确的端口速查

etcd `12379-12381`（peer `12389-12391`）· Redis6.2 `16379-16384` · Redis7.2 `17379-17384`（**不是 6379**）· Redis7.2 单机 `18079` · Redis Insight `18080` · PG 集群 `15432` · **PG HA `15450` RW / `15451` RO + VIP `192.168.1.200`** · MySQL MGR `13306-13308` · ProxySQL `16033`（admin `16032`）· Nacos `18948/18951/18954` · MinIO API `19000-19005`（console `19100-19105`）· ES `19200-19205` · Kafka `29092/29094/29096`（controller `+1`）· Kafka UI `18083` · Gitea `13080` · Nexus `18081` / Docker `18082` · Jenkins `18880` · Sonar `18090` · nginx `18080` · 前端 web `13000` / ui-docs `13001` / med-go `13010` / 统一入口 `13011` · 后端单体 `9005`

## 八、磁盘与镜像

```bash
docker system df          # 当前：Images ~80GB / BuildCache ~41GB / Volumes 277MB
docker images -q | wc -l  # 镜像条目数
```

**清理时必须保留**（删了会让集成测试/发版失败）：

- 集成测试（Testcontainers）：`postgres:15`、`postgres:16-alpine`、`redis:7`、`redis:7-alpine`、`nacos/nacos-server:v2.4.3-slim`、`testcontainers/ryuk:0.12.0`
- 发版扫描：`ghcr.io/aquasecurity/trivy:0.57.1`、`localhost:18082/security/trivy-db:2`、`localhost:18082/security/trivy-java-db:1`

**本地有、Nexus 里可能没有的**：删本地镜像前先查 registry
`curl -u admin:PASS http://127.0.0.1:18082/v2/<ns>/<name>/tags/list`，否则 `docker compose up` 会因 `not found` 失败。

## 九、已知故障与排障

| 症状 | 根因 | 处置 |
|---|---|---|
| MinIO 全崩 `grid: local host () not found in cluster setup` | `.env` 的 `MINIO_HOST_IP` 是旧网段 | 走 `dev.sh`（自动探测），或手工 `export MINIO_HOST_IP=<当前实绑IP>` |
| keepalived VIP 绑不上 | ① 硬编码 `interface eth0`（现网 `eth2`）② 挂载死路径 | 用 `${KEEPALIVED_IFACE}`；挂 `/usr/local/etc/keepalived/`；进容器确认 |
| ES 反复 `Exited (78)` | 宿主 `vm.max_map_count < 262144` | **sysctl 归用户管，agent 不许写宿主内核参数**——报告值并把命令交给用户。当前已由 `/etc/wsl.conf` 的 `[boot] command` 持久化（禁写 `systemd=true`） |
| `Found orphan containers` warning | 拆分 compose 后跨文件容器被视为 orphan | **正常，属预期**；**禁止加 `--remove-orphans`** |
| 应用起来但接口报集群/分区错 | Lettuce 持有旧拓扑缓存 | 重启应用进程（或等自适应刷新） |
| Redis 容器 up 但 `CLUSTERDOWN` | 还没建集群 | `redis-cluster-init.sh <ver>` |
| `bind() failed (98: Address in use)` | 端口撞（如 nginx 与 med-go 曾都是 13010） | `bash docker/scripts/check-ports.sh` + `ss -lntp` 定位 |

## 十、红线

1. **不改任何 `restart:` 策略**，不加"自动重启便利"。
2. **不写宿主内核参数**（`sysctl` 等）——报告并把命令交给用户。
3. **不用 `--remove-orphans`**。
4. **启动应用前必须逐项查基础设施并报告**，不许静默死等。
5. `drizzlepal-backend-bootstrap`（单体）与 gateway **互斥**，共用 9005，只起一个。
6. 改 `.env` 端口/密码要跑 `check-ports.sh` 校验；改模板要重新渲染并进容器确认。
7. 拆分后的 compose **不能跨文件用 `depends_on`**，起 nginx 之类前先确认上游已起。
