package com.drizzlepal.domains.auth.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.drizzlepal.domains.auth.domain.model.valueobject.TableIdentityDomainValueObj;

/**
 * 外键依赖拓扑排序器：父表排在子表之前；出现循环依赖时跳过环边，保持稳定顺序。
 */
final class DependencySortDomainInfraPort implements InfrastructurePort {

    /** 待排序表集合（保持原始稳定顺序）。 */
    private final List<TableIdentityDomainValueObj> tables;

    /** 每张表的直接父表（外键引用目标）集合。 */
    private final Map<String, List<TableIdentityDomainValueObj>> parentsByTable;

    /** 表键集合（用于快速判断父表是否在待排序集合中）。 */
    private final Set<String> tableKeys;

    /** 已就绪（已输出）的表键集合。 */
    private final Set<String> settled = new LinkedHashSet<>();

    /** 正在访问的表键集合（用于环检测）。 */
    private final Set<String> visiting = new LinkedHashSet<>();

    /** 拓扑排序结果（父表在前）。 */
    private final List<TableIdentityDomainValueObj> sorted = new ArrayList<>();

    /**
     * 构造拓扑排序器。
     *
     * @param tables
     *        待排序表集合（保持原始稳定顺序）
     * @param parentsByTable
     *        每张表的直接父表（外键引用目标）集合
     */
    DependencySortDomainInfraPort(List<TableIdentityDomainValueObj> tables,
            Map<String, List<TableIdentityDomainValueObj>> parentsByTable) {
        this.tables = tables;
        this.parentsByTable = parentsByTable;
        this.tableKeys = new LinkedHashSet<>();
        for (TableIdentityDomainValueObj table : tables) {
            this.tableKeys.add(table.getKey());
        }
    }

    /**
     * 执行拓扑排序。
     *
     * @return 父表在前的稳定排序结果
     */
    List<TableIdentityDomainValueObj> sorted() {
        for (TableIdentityDomainValueObj table : tables) {
            visit(table);
        }
        return sorted;
    }

    private void visit(TableIdentityDomainValueObj table) {
        String key = table.getKey();
        if (settled.contains(key) || visiting.contains(key)) {
            return;
        }
        visiting.add(key);
        for (TableIdentityDomainValueObj parent : parentsByTable.getOrDefault(key, List.of())) {
            if (tableKeys.contains(parent.getKey())) {
                visit(parent);
            }
        }
        visiting.remove(key);
        settled.add(key);
        sorted.add(table);
    }

}
