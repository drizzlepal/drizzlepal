package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScopeDomainValueObj;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class ResourceAccessAppDto  implements ApplicationDto{

    private final boolean granted;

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
