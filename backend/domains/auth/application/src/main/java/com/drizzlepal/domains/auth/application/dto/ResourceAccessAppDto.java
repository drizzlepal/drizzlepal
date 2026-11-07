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

    public ResourceAccessAppDto(boolean granted, DataAccessScopeDomainValueObj dataScope) {
        this.granted = granted;
        this.dataScope = dataScope;
    }

    public boolean isGranted() {
        return granted;
    }

    public DataAccessScopeDomainValueObj getDataScope() {
        return dataScope;
    }

}
