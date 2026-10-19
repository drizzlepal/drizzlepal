package com.drizzlepal.domains.auth.infrastructure.port;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.valueobject.TableIdentity;

/**
 * 外键依赖拓扑排序器：父表排在子表之前；出现循环依赖时跳过环边，保持稳定顺序。
 */
final class DependencySort {

    private final List<TableIdentity> tables;

    private final Map<String, List<TableIdentity>> parentsByTable;

    private final Set<String> tableKeys;

    private final Set<String> settled = new LinkedHashSet<>();

    private final Set<String> visiting = new LinkedHashSet<>();

    private final List<TableIdentity> sorted = new ArrayList<>();

    /**
     * 构造拓扑排序器。
     *
     * @param tables 待排序表集合（保持原始稳定顺序）
     * @param parentsByTable 每张表的直接父表（外键引用目标）集合
     */
    DependencySort(List<TableIdentity> tables, Map<String, List<TableIdentity>> parentsByTable) {
        this.tables = tables;
        this.parentsByTable = parentsByTable;
        this.tableKeys = new LinkedHashSet<>();
        for (TableIdentity table : tables) {
            this.tableKeys.add(table.key());
        }
    }

    /**
     * 执行拓扑排序。
     *
     * @return 父表在前的稳定排序结果
     */
    List<TableIdentity> sorted() {
        for (TableIdentity table : tables) {
            visit(table);
        }
        return sorted;
    }

    private void visit(TableIdentity table) {
        String key = table.key();
        if (settled.contains(key) || visiting.contains(key)) {
            return;
        }
        visiting.add(key);
        for (TableIdentity parent : parentsByTable.getOrDefault(key, List.of())) {
            if (tableKeys.contains(parent.key())) {
                visit(parent);
            }
        }
        visiting.remove(key);
        settled.add(key);
        sorted.add(table);
    }

}
