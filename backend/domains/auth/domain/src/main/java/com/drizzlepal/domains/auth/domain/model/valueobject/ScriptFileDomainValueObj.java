package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;


import java.util.List;

/**
 * 单个备份脚本文件：zip 内的条目名与其拆分后的 SQL 语句列表（按原文件顺序）。
 *
 * @param name
 *        脚本文件条目名（如 sql/schema/table.sql）
 * @param statements
 *        已拆分的 SQL 语句列表
 */
public record ScriptFileDomainValueObj(String name, List<String> statements) implements DomainValueObject {

    /**
     * 构造脚本文件并复制语句列表。
     *
     * @param name
     *        脚本文件条目名
     * @param statements
     *        SQL 语句列表
     */
    public ScriptFileDomainValueObj {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("脚本文件名不能为空");
        }
        statements = statements == null ? List.of() : List.copyOf(statements);
    }

}
