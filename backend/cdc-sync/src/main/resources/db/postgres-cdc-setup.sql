-- PostgreSQL 源库逻辑复制前置配置（在源库执行）
-- 1) 确认 wal_level = logical（postgresql.conf），需重启生效
--    SHOW wal_level;  -- 应为 logical

-- 2) 为需要同步的表补充 REPLICA IDENTITY FULL
--    使 update/delete 事件的 before 镜像包含完整旧值，便于幂等删除
ALTER TABLE public.content REPLICA IDENTITY FULL;
ALTER TABLE public.tag REPLICA IDENTITY FULL;

-- 3) 创建发布（Debezium 若配置 publication.autocreate.mode=filtered 可自动创建；
--    这里显式创建以便权限可控）
--    若已存在先删除: DROP PUBLICATION IF EXISTS dp_cdc_publication;
CREATE PUBLICATION dp_cdc_publication FOR TABLE public.content, public.tag;

-- 4) 确认复制用户具备复制权限
--    ALTER ROLE devuser WITH REPLICATION;
