package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

import java.util.List;

/**
 * 单个备份脚本文件：zip 内的条目名与其拆分后的 SQL 语句列表（按原文件顺序）。
 *
 */
public class ScriptFileDomainValueObj implements DomainValueObject {

    /** 脚本文件名（zip 内条目名）。 */
    private final String name;

    /** 拆分后的 SQL 语句列表（按原文件顺序）。 */
    private final List<String> statements;

    /**
     * 构造备份脚本文件条目。
     *
     * @param name       脚本文件名（zip 内条目名）
     * @param statements 拆分后的 SQL 语句列表（按原文件顺序）
     */
    public ScriptFileDomainValueObj(String name, List<String> statements) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("脚本文件名不能为空");
        }
        this.name = name;
        this.statements = statements == null ? List.of() : List.copyOf(statements);
    }

    /** 获取脚本文件名。 */
    public String getName() {
        return name;
    }

    /** 获取拆分后的 SQL 语句列表。 */
    public List<String> getStatements() {
        return statements;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ScriptFileDomainValueObj that = (ScriptFileDomainValueObj) o;
        return name.equals(that.name) && statements.equals(that.statements);
    }

    @Override
    public int hashCode() {
        int result = name.hashCode();
        result = 31 * result + statements.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "ScriptFileDomainValueObj{name='" + name + "', statements=" + statements + "}";
    }

}
