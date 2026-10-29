package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScope;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class ResourceAccessAppDto  implements ApplicationDto{

    private final boolean granted;

    private final DataAccessScope dataScope;

    public ResourceAccessAppDto(boolean granted, DataAccessScope dataScope) {
        this.granted = granted;
        this.dataScope = dataScope;
    }

    public boolean isGranted() {
        return granted;
    }

    public DataAccessScope getDataScope() {
        return dataScope;
    }

}
