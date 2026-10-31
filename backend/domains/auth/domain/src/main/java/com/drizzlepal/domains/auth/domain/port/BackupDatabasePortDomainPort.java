package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;
import com.drizzlepal.domains.auth.domain.model.valueobject.ScriptFileDomainValueObj;

import java.util.List;

import com.drizzlepal.domains.auth.domain.model.valueobject.TableIdentityDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableMetadataDomainValueObj;

/**
 * 备份数据库端口：枚举本 PG 实例全部非系统 schema 的 BASE TABLE、读取表元数据与行、 执行导入脚本。实现位于基础设施层（纯
 * JDBC），本接口保持领域层纯 Java 无 Spring 依赖。
 */
public interface BackupDatabasePortDomainPort extends DomainPort {

    /**
     * 枚举全部待备份表：排除 information_schema/pg_catalog、排除 table_name LIKE
     * 'databasechangelog%'、排除视图，并按外键依赖拓扑排序（父表在前，便于导入时先插父表）。
     *
     * @return 表标识列表（拓扑有序）
     */
    List<TableIdentityDomainValueObj> listTables();

    /**
     * 读取单表元数据：物理列顺序、主键列、外键引用的父表。
     *
     * @param table
     *        表标识
     * @return 表元数据
     */
    TableMetadataDomainValueObj describeTable(TableIdentityDomainValueObj table);

    /**
     * 流式读取表全部行（含软删除行），逐行回调消费者。
     *
     * @param table
     *        表标识
     * @param metadata
     *        表元数据（提供列顺序）
     * @param consumer
     *        行消费者
     * @return 实际读取的行数
     */
    long readTableRows(TableIdentityDomainValueObj table, TableMetadataDomainValueObj metadata,
            RowConsumerDomainPort consumer);

    /**
     * 在单事务内执行整批脚本文件（纯 upsert 语义）。执行前尝试关闭外键触发器，
     * 结束时恢复；任一语句失败则整体回滚并抛出应用层异常，异常信息含出错文件与语句序号。
     *
     * @param files
     *        脚本文件列表（按执行顺序）
     */
    void executeScript(List<ScriptFileDomainValueObj> files);

}
