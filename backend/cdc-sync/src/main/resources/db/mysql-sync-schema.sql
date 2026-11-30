-- CDC 目标库镜像表结构（首次部署时执行）
CREATE DATABASE IF NOT EXISTS drizzlepal_cdc
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE drizzlepal_cdc;

-- 内容镜像表
CREATE TABLE IF NOT EXISTS cdc_content (
    id          VARCHAR(64) NOT NULL COMMENT '源主键',
    op          CHAR(1)     NOT NULL COMMENT '操作类型 c/u/d/r',
    payload     JSON        NOT NULL COMMENT 'Debezium after/before 完整行快照',
    synced_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内容表 CDC 镜像';

-- 标签镜像表
CREATE TABLE IF NOT EXISTS cdc_tag (
    id          VARCHAR(64) NOT NULL COMMENT '源主键',
    op          CHAR(1)     NOT NULL COMMENT '操作类型 c/u/d/r',
    payload     JSON        NOT NULL COMMENT 'Debezium after/before 完整行快照',
    synced_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签表 CDC 镜像';
