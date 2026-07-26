-- ============================================================
-- 集群初始化脚本
-- 放在 /docker-entrypoint-initdb.d/ 目录下
-- 集群首次启动后由 entrypoint 自动执行（仅一次）
-- 幂等设计（IF NOT EXISTS），可重复执行
-- ============================================================

-- 业务域 A
CREATE SCHEMA IF NOT EXISTS domain_a;

CREATE ROLE domain_a_owner NOLOGIN;
GRANT USAGE ON SCHEMA domain_a TO domain_a_owner;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA domain_a TO domain_a_owner;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA domain_a TO domain_a_owner;
ALTER DEFAULT PRIVILEGES IN SCHEMA domain_a GRANT ALL ON TABLES TO domain_a_owner;
ALTER DEFAULT PRIVILEGES IN SCHEMA domain_a GRANT ALL ON SEQUENCES TO domain_a_owner;

CREATE ROLE domain_a_read NOLOGIN;
GRANT USAGE ON SCHEMA domain_a TO domain_a_read;
GRANT SELECT ON ALL TABLES IN SCHEMA domain_a TO domain_a_read;
ALTER DEFAULT PRIVILEGES IN SCHEMA domain_a GRANT SELECT ON TABLES TO domain_a_read;

CREATE ROLE domain_a_write NOLOGIN;
GRANT USAGE ON SCHEMA domain_a TO domain_a_write;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA domain_a TO domain_a_write;

-- 业务域 B
CREATE SCHEMA IF NOT EXISTS domain_b;

CREATE ROLE domain_b_owner NOLOGIN;
GRANT USAGE ON SCHEMA domain_b TO domain_b_owner;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA domain_b TO domain_b_owner;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA domain_b TO domain_b_owner;
ALTER DEFAULT PRIVILEGES IN SCHEMA domain_b GRANT ALL ON TABLES TO domain_b_owner;
ALTER DEFAULT PRIVILEGES IN SCHEMA domain_b GRANT ALL ON SEQUENCES TO domain_b_owner;

CREATE ROLE domain_b_read NOLOGIN;
GRANT USAGE ON SCHEMA domain_b TO domain_b_read;
GRANT SELECT ON ALL TABLES IN SCHEMA domain_b TO domain_b_read;
ALTER DEFAULT PRIVILEGES IN SCHEMA domain_b GRANT SELECT ON TABLES TO domain_b_read;

CREATE ROLE domain_b_write NOLOGIN;
GRANT USAGE ON SCHEMA domain_b TO domain_b_write;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA domain_b TO domain_b_write;

-- 业务用户（继承对应域的角色）
-- 密码由环境变量注入，这里只是占位
-- CREATE USER app_user_a WITH PASSWORD '${DOMAIN_A_USER_PASSWORD}';
-- CREATE USER app_user_b WITH PASSWORD '${DOMAIN_B_USER_PASSWORD}';
-- GRANT domain_a_owner TO app_user_a;
-- GRANT domain_b_owner TO app_user_b;

-- ============================================================
-- Gitea
-- ============================================================
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'gitea') THEN
        CREATE USER gitea WITH PASSWORD 'dev@node@01';
    END IF;
END
$$;

SELECT 'CREATE DATABASE gitea OWNER gitea'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'gitea')\gexec

GRANT ALL PRIVILEGES ON DATABASE gitea TO gitea;
ALTER DATABASE gitea OWNER TO gitea;
