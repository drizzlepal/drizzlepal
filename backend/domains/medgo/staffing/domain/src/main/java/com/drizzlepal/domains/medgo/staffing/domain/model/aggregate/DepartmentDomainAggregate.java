package com.drizzlepal.domains.medgo.staffing.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj;

/** 医院科室聚合。 */
public class DepartmentDomainAggregate extends AbstractAuditableAggregate {

    /** 科室标识。 */
    private final DepartmentIdDomainValueObj id;

    /** 科室名称。 */
    private String name;

    /** 科室别名。 */
    private String alias;

    /** 科室简介。 */
    private String description;

    /** 排序值（越小越靠前）。 */
    private int sort;

    /**
     * 构造科室聚合。
     *
     * @param id
     *        科室标识
     * @param name
     *        科室名称
     * @param alias
     *        科室别名
     * @param description
     *        科室简介
     * @param sort
     *        排序值（越小越靠前）
     */
    public DepartmentDomainAggregate(DepartmentIdDomainValueObj id, String name, String alias, String description,
            int sort) {
        this.id = id;
        this.name = requireText(name, "科室名称不能为空");
        this.alias = alias;
        this.description = description;
        this.sort = sort;
    }

    public DepartmentIdDomainValueObj getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAlias() {
        return alias;
    }

    public String getDescription() {
        return description;
    }

    public int getSort() {
        return sort;
    }

    /**
     * 更新科室资料。
     *
     * @param name
     *        科室名称
     * @param alias
     *        科室别名
     * @param description
     *        科室简介
     * @param sort
     *        排序值
     */
    public void updateProfile(String name, String alias, String description, int sort) {
        this.name = requireText(name, "科室名称不能为空");
        this.alias = alias;
        this.description = description;
        this.sort = sort;
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

}