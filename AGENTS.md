# AGENTS.md

## Scope
- This repo is infrastructure for local dev clusters. The `docker/` directory is now organized into exactly three folders: `environments`, `developments`, and `scripts`.

## Structure that matters
- `docker/environments/` holds a single Vagrant environment (`dev`) with a `Vagrantfile` and a shared `common/bootstrap.sh`. The VM only provisions a fixed private IP, a fixed hostname, Docker, and SSH passwordless login (key auth, password auth disabled). It does NOT deploy any service; business stacks are run via the `developments/` compose files.
- `docker/developments/` holds one flat `*.yml` Compose file per service (host network mode, `network_mode: host`). All service configs share a single `docker/developments/.env`.
- Service-specific support files (templates, sidecar configs) live in per-service subfolders under `developments/`, e.g. `mysql/8.0-mgr/`, `postgres/18-ha/`, `nexus3/`. The compose `*.yml` files themselves stay flat.
- `docker/scripts/` holds helper scripts, e.g. `dev.sh` (up/down/ps/config per service or all) and `redis-cluster-init.sh`.

## Environment / config model
- All development ports live in the range `10000-39999` and are centrally defined in `docker/developments/.env` (host IP, passwords, and every service port). Edit that single file to change ports/credentials; never hardcode inside compose files.
- Because every compose uses `network_mode: host`, containers bind directly to the configured ports; there is no `ports:` mapping. `docker compose` must be invoked with `--env-file ./developments/.env` so `${VAR}` interpolation resolves (the service `env_file:` entries also point at this root `.env`).

## How to run things
- Start a single service: `bash docker/scripts/dev.sh up <name>` where `<name>` matches a flat `developments/<name>.yml`, e.g. `etcd-3.5`, `redis-6.2-cluster`, `postgres-18-cluster`, `mysql-8.0-mgr`, `minio-cluster`, `elasticsearch-8.15`, `nacos-3.1-cluster`, `nexus3`, `gitea`.
- Start everything: `bash docker/scripts/dev.sh up-all`. `down-all`, `ps`, and `config` are also supported.
- Redis clusters need an extra `create` step after the containers are up: `bash docker/scripts/redis-cluster-init.sh 6.2` or `... 7.2`.
- Vagrant environments: `cd docker/environments/dev && vagrant up`; the VM provides only the base OS with Docker, fixed IP (`192.168.56.10`), hostname (`dev-node01`), and SSH key login. Business stacks are deployed separately via the `developments/` compose files (copy/clone them into the VM and run with `docker/scripts/dev.sh`).

## Verification
- Render check: `bash docker/scripts/dev.sh config <name>` (runs `docker compose --env-file .env -f <name>.yml config -q`). All 14 compose files currently pass `config`.
- There is no repo-level test/lint/CI. Verification is compose config rendering, then targeted `up -d` and container health checks.

## Editing conventions
- Keep `docker/developments/.env` the single source of truth for ports and passwords.
- When adding a service, create a flat `<service>.yml` in `developments/` plus any support files in a `developments/<service>/` folder, and add its ports to `.env` within the `10000-39999` range.
- Runtime data lives under `docker/developments/data/` and is gitignored.

## Additional sub-agent responsibilities
- The infrastructure sub-agent is the implementation owner for runtime, deployment, and local environment requirements routed into `infrastructure/`.
- Before changing files, it must analyze the requirement, identify affected compose files, env values, and verification commands, and report any backend/frontend dependency to the root agent.
- Any behavior change must be covered by the right verification step (compose config rendering, container startup checks). If verification cannot run, the blocker and risk must be reported explicitly.
- After implementation, it must summarize changed files, executed verification, remaining risks, and any runtime contract changes requiring root-agent coordination.
