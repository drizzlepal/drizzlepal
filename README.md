# Drizzlepal Infrastructure

Infrastructure management for the drizzlepal project — environment variables, docker-compose generation, and container lifecycle.

## Prerequisites

- [mise](https://mise.jdx.dev) — manages Node.js version (see `mise.toml`)

```bash
mise install
```

## Setup

```bash
npm install
```

## Usage

### Start containers

```bash
# Use dev environment (default)
npm run docker:up

# Use test environment
npm run docker:up -- --env=test
```

### Stop containers

```bash
npm run docker:down
```

### View logs

```bash
npm run docker:logs
```

### Reload (stop + start)

```bash
bash shared/scripts/reload-container-template.sh [env]
```

## Environment Variables

### Structure

```
environments/
├── dev/
│   ├── .env      # dev environment variables
│   └── hosts     # hostname/IP mappings
└── test/
    └── .env      # test environment variables
```

### Required Variables

| Variable | Type | Description |
|----------|------|-------------|
| `PROJECT_ROOT` | string | Absolute path to the project root |
| `PG_PORT` | number | PostgreSQL host port |
| `NODE1_HOSTNAME` | string | Hostname for node 1 |
| `NODE1_HOST_IP` | string | IP address for node 1 |
| `NODE2_HOSTNAME` | string | Hostname for node 2 |
| `NODE2_HOST_IP` | string | IP address for node 2 |
| `NODE3_HOSTNAME` | string | Hostname for node 3 |
| `NODE3_HOST_IP` | string | IP address for node 3 |
| `NODE4_HOSTNAME` | string | Hostname for node 4 |
| `NODE4_HOST_IP` | string | IP address for node 4 |
| `NODE5_HOSTNAME` | string | Hostname for node 5 |
| `NODE5_HOST_IP` | string | IP address for node 5 |
| `NODE6_HOSTNAME` | string | Hostname for node 6 |
| `NODE6_HOST_IP` | string | IP address for node 6 |

### Variable Interpolation

Variables can reference other variables using `${VAR}` or `$VAR` syntax within the same `.env` file.

## How It Works

1. `npm run docker:up` invokes `shared/scripts/docker-compose/cli.ts` via `tsx`
2. The CLI loads the environment from `environments/<env>/.env`
3. It validates all required variables against the schema in `shared/configs/env-schema.ts`
4. It generates resolved `docker-compose.yaml` files for each app in `apps/<app>/`
5. It runs `docker compose up -d` for each generated file

## Apps

- `postgres` — PostgreSQL 18.1 with host networking
