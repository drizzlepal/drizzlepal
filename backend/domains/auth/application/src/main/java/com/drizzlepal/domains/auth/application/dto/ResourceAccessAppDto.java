package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScopeDomainValueObj;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class ResourceAccessAppDto implements ApplicationDto {

    /**
     * 是否授权
     */
    private final boolean granted;

    /**
     * 数据访问范围
     */
    private final DataAccessScopeDomainValueObj dataScope;

    /** 构造资源访问权限结果。 */
    public ResourceAccessAppDto(boolean granted, DataAccessScopeDomainValueObj dataScope) {
        this.granted = granted;
        this.dataScope = dataScope;
    }

    /** 是否已授权。 */
    public boolean isGranted() {
        return granted;
    }

    /** 获取数据访问范围。 */
    public DataAccessScopeDomainValueObj getDataScope() {
        return dataScope;
    }

}
