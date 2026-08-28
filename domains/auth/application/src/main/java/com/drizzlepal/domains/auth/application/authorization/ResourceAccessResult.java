package com.drizzlepal.domains.auth.application.authorization;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

public class ResourceAccessResult extends AbstractApplicationResult {

    private final boolean granted;

    private final DataAccessScope dataScope;

    public ResourceAccessResult(boolean granted, DataAccessScope dataScope) {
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
