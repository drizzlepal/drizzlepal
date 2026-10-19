package com.drizzlepal.domains.auth.domain.model.valueobject;

import java.util.List;

/**
 * 备份表元数据：表标识 + 列名列表（按物理列顺序） + 主键列列表 + 外键引用的父表列表。
 *
 * @param table
 *        表标识
 * @param columns
 *        列名列表（按 ordinal_position 排序）
 * @param primaryKeyColumns
 *        主键列列表（按主键内顺序；无主键时为空列表）
 * @param referencedTables
 *        外键引用的父表列表（用于导出拓扑排序）
 */
public record TableMetadata(TableIdentity table, List<String> columns, List<String> primaryKeyColumns,
        List<TableIdentity> referencedTables) {

    /**
     * 构造表元数据并做空值归一化（空列表归一，防止调用方传入可变列表）。
     *
     * @param table
     *        表标识
     * @param columns
     *        列名列表
     * @param primaryKeyColumns
     *        主键列列表
     * @param referencedTables
     *        外键引用的父表列表
     */
    public TableMetadata {
        if (table == null) {
            throw new IllegalArgumentException("表标识不能为空");
        }
        columns = columns == null ? List.of() : List.copyOf(columns);
        primaryKeyColumns = primaryKeyColumns == null ? List.of() : List.copyOf(primaryKeyColumns);
        referencedTables = referencedTables == null ? List.of() : List.copyOf(referencedTables);
    }

    /**
     * 是否存在主键（决定 upsert 冲突子句形态）。
     *
     * @return 有主键返回 true，无主键返回 false
     */
    public boolean hasPrimaryKey() {
        return !primaryKeyColumns.isEmpty();
    }

}
