# AGENTS.md

## Scope
- This repo is infrastructure for local dev clusters. The `docker/` directory is organized into exactly three folders: `environments`, `developments`, and `scripts`.

## Structure that matters
- `docker/environments/` holds a single Vagrant environment (`dev`) with a `Vagrantfile` and a shared `common/bootstrap.sh`. The VM only provisions a fixed private IP, a fixed hostname, Docker, and SSH passwordless login (key auth, password auth disabled). It does NOT deploy any service; business stacks are run via the `developments/` compose files.
- `docker/developments/` holds one flat `*.yml` Compose file per service (host network mode, `network_mode: host`). All service configs share a single `docker/developments/.env`.
- Service-specific support files (templates, sidecar configs) live in per-service subfolders under `developments/`, e.g. `mysql/8.0-mgr/`, `postgres/18-ha/`, `nexus3/`. The compose `*.yml` files themselves stay flat.
- `docker/scripts/` holds helper scripts, e.g. `dev.sh` (up/down/ps/config per service or all) and `redis-cluster-init.sh`.

## Environment / config model
- All development ports live in the range `10000-39999` and are centrally defined in `docker/developments/.env` (host IP, passwords, and every service port). Edit that single file to change ports/credentials; never hardcode inside compose files.
- Because every compose uses `network_mode: host`, containers bind directly to the configured ports; there is no `ports:` mapping. `docker compose` must be invoked with `--env-file ./developments/.env` so `${VAR}` interpolation resolves (the service `env_file:` entries also point at this root `.env`).
- `check-ports.sh` validates all `*PORT*` env vars are numeric and in range. Exceptions go in `ALLOW_OUT_OF_RANGE` (e.g. `KAFKA_UI_PORT` for kafbat image's fixed port config).

## Service ports

| Service | Compose file | Key ports |
|---------|-------------|-----------|
| Redis 6.2 cluster | `redis-6.2-cluster.yml` | 16379-16384 (data), 26379-26384 (bus) |
| Redis 7.2 cluster | `redis-7.2-cluster.yml` | 17379-17384 (data), 27379-27384 (bus) |
| Redis Insight | `redis-insight.yml` | 18080 |
| PostgreSQL 18 | `postgres-18-cluster.yml` | 15432 |
| MySQL 8.0 MGR | `mysql-8.0-mgr.yml` | 13306 |
| MinIO cluster | `minio-cluster.yml` | 19000-19005 |
| Elasticsearch 8.15 | `elasticsearch-8.15.yml` | 19200-19202 |
| Nacos 3.1 cluster | `nacos-3.1-cluster.yml` | 18840-18842 |
| Nacos (no auth) | `nacos-without-auth.yml` | 18840-18841 |
| etcd 3.5 | `etcd-3.5.yml` | 12379-12383 |
| Kafka cluster | `kafka-cluster.yml` | 29092-29097 (broker+controller) |
| Kafka UI | `kafka-ui.yml` | 18083 |
| Nexus3 | `nexus3.yml` | 18081 |
| Gitea | `gitea.yml` | 13000-13001 |
| Jenkins | `jenkins.yml` | 18082 |
| SonarQube | `sonarqube.yml` | 19900 |
| Backend monolith | `backend-bootstrap.yml` | 9005 |
| Backend gateway | `backend-gateway.yml` | 9005 |
| Backend auth | `backend-auth.yml` | (app ports) |
| Backend tag | `backend-tag.yml` | (app ports) |
| Backend schedule | `backend-schedule.yml` | (app ports) |
| Backend content | `backend-content.yml` | (app ports) |
| Backend workflow | `backend-workflow.yml` | (app ports) |
| Backend medgo-staffing | `backend-medgo-staffing.yml` | 9070（Dubbo 9071-9073） |
| Backend medgo-shift | `backend-medgo-shift.yml` | 9080（Dubbo 9081-9083） |
| Backend medgo-registration | `backend-medgo-registration.yml` | 9090（Dubbo 9091-9093） |


## How to run things
- Start a single service: `bash docker/scripts/dev.sh up <name>` where `<name>` matches a flat `developments/<name>.yml`, e.g. `redis-6.2-cluster`, `kafka-cluster`, `kafka-ui`.
- Start everything: `bash docker/scripts/dev.sh up-all`. `down-all`, `ps`, and `config` are also supported.
- Redis clusters need an extra `create` step after the containers are up: `bash docker/scripts/redis-cluster-init.sh 6.2` or `... 7.2`.

## Hard rules for app startup (do not violate)
- **Never change any `restart:` policy.** Backend compose files stay `restart: no`, frontend stays `unless-stopped`. Application and infrastructure lifecycles are started explicitly by a human; do not add auto-restart "conveniences".
- **Always check infrastructure health before starting backend or frontend.** Check items one by one and report status; do not block in a silent wait loop. Minimum set:
  ```bash
  cd infrastructure/docker/developments
  docker ps --format "{{.Names}}\t{{.Status}}" | grep -E "dev-|drizzlepal-"
  redis-cli -p 17379 cluster info | grep -E "cluster_state|cluster_size"   # expect ok / 3
  curl -s http://127.0.0.1:18948/nacos/v1/console/health/readiness          # expect UP
  curl -s http://127.0.0.1:19200/_cluster/health | grep -o '"status":"[a-z]*"'
  curl -s -o /dev/null -w "minio=%{http_code}\n" http://127.0.0.1:19000/minio/health/live
  ```
- One-time steps (`redis-cluster-init.sh 7.2`, Nacos database creation + DataId import) are verified separately right after infrastructure comes up, not bundled with app startup.
- After a host reboot, Elasticsearch nodes exit with code 78 unless the host has `vm.max_map_count >= 262144`. This sysctl is owned/operated by the user; the infra agent must not write host kernel parameters. Report the value and hand over the command instead.
- Vagrant environments: `cd docker/environments/dev && vagrant up`; the VM provides only the base OS with Docker, fixed IP (`192.168.56.10`), hostname (`dev-node01`), and SSH key login. Business stacks are deployed separately via the `developments/` compose files.

## Verification
- Render check: `bash docker/scripts/dev.sh config <name>` (runs `docker compose --env-file .env -f <name>.yml config -q`). All 19 compose files currently pass `config`.
- There is no repo-level test/lint/CI. Verification is compose config rendering, then targeted `up -d` and container health checks.

## Editing conventions
- Keep `docker/developments/.env` the single source of truth for ports and passwords.
- When adding a service, create a flat `<service>.yml` in `developments/` plus any support files in a `developments/<service>/` folder, and add its ports to `.env` within the `10000-39999` range.
- Runtime data lives under `docker/developments/data/` and is gitignored.

## Image notes
- **Kafka UI**: Uses `ghcr.io/kafbat/kafka-ui:latest`. Port configured via `SERVER_PORT` env var (e.g. `SERVER_PORT=${KAFKA_UI_PORT}`). The `KAFKA_UI_PORT` var in `.env` controls the port.
- **Kafka cluster**: Uses `apache/kafka:3.8.0` in KRaft mode (no Zookeeper). Env vars use `KAFKA_*` prefix mapped to `server.properties`.
- **Redis Insight**: Uses `redisinsight:2.48` with `RI_APP_PORT` env var for port configuration.
- **Docker registry**: `docker.xuanyuan.me` returns 403 for namespaced images. Use `ghcr.io/kafbat/*`, `docker.elastic.co/*`, `docker.gitea.com/*`, `ghcr.io/*` instead of `docker.io` for non-library images.

## Additional sub-agent responsibilities
- The infrastructure sub-agent is the implementation owner for runtime, deployment, and local environment requirements routed into `infrastructure/`.
- Before changing files, it must analyze the requirement, identify affected compose files, env values, and verification commands, and report any backend/frontend dependency to the root agent.
- Any behavior change must be covered by the right verification step (compose config rendering, container startup checks). If verification cannot run, the blocker and risk must be reported explicitly.
- After implementation, it must summarize changed files, executed verification, remaining risks, and any runtime contract changes requiring root-agent coordination.
