package com.drizzlepal.domains.auth.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.auth.domain.model.valueobject.TableIdentityDomainValueObj;

/**
 * {@link DependencySortDomainInfraPort} 单元测试：外键依赖拓扑排序（父表在前、环跳过、稳定顺序）。
 */
class DependencySortDomainInfraPortTest {

    private static TableIdentityDomainValueObj t(String schema, String table) {
        return new TableIdentityDomainValueObj(schema, table);
    }

    @Test
    void sorted_parentBeforeChild() {
        List<TableIdentityDomainValueObj> tables = List.of(t("public", "orders"), t("public", "users"));
        Map<String, List<TableIdentityDomainValueObj>> parents = new LinkedHashMap<>();
        parents.put("public.orders", List.of(t("public", "users")));

        TestIo.input("tables", tables.size());
        List<TableIdentityDomainValueObj> result = new DependencySortDomainInfraPort(tables, parents).sorted();

        TestIo.output("size", result.size());
        assertEquals(2, result.size());
        assertEquals("public.users", result.get(0).getKey());
        assertEquals("public.orders", result.get(1).getKey());
    }

    @Test
    void sorted_noDependency_keepsStableOrder() {
        List<TableIdentityDomainValueObj> tables = List.of(t("public", "a"), t("public", "b"), t("public", "c"));

        TestIo.input("tables", tables.size());
        List<TableIdentityDomainValueObj> result = new DependencySortDomainInfraPort(tables, Map.of()).sorted();

        TestIo.output("size", result.size());
        assertEquals(List.of("public.a", "public.b", "public.c"),
                result.stream().map(TableIdentityDomainValueObj::getKey).toList());
    }

    @Test
    void sorted_cycle_skipsBackEdge() {
        // a -> b -> a 环，b 为 a 的父表，a 为 b 的父表；期望不抛异常并输出所有表
        List<TableIdentityDomainValueObj> tables = List.of(t("public", "a"), t("public", "b"));
        Map<String, List<TableIdentityDomainValueObj>> parents = new LinkedHashMap<>();
        parents.put("public.a", List.of(t("public", "b")));
        parents.put("public.b", List.of(t("public", "a")));

        TestIo.input("tables", tables.size());
        List<TableIdentityDomainValueObj> result = new DependencySortDomainInfraPort(tables, parents).sorted();

        TestIo.output("size", result.size());
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(t -> "public.a".equals(t.getKey())));
        assertTrue(result.stream().anyMatch(t -> "public.b".equals(t.getKey())));
    }

    @Test
    void sorted_parentNotInTables_ignored() {
        // 父表不在待排序集合中，应只输出自身
        List<TableIdentityDomainValueObj> tables = List.of(t("public", "child"));
        Map<String, List<TableIdentityDomainValueObj>> parents = new LinkedHashMap<>();
        parents.put("public.child", List.of(t("public", "missing-parent")));

        TestIo.input("tables", tables.size());
        List<TableIdentityDomainValueObj> result = new DependencySortDomainInfraPort(tables, parents).sorted();

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
        assertEquals("public.child", result.get(0).getKey());
    }

    @Test
    void sorted_emptyTables_returnsEmpty() {
        TestIo.input("tables", 0);
        List<TableIdentityDomainValueObj> result = new DependencySortDomainInfraPort(List.of(), Map.of()).sorted();

        TestIo.output("size", result.size());
        assertTrue(result.isEmpty());
    }
}
