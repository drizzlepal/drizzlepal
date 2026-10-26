package com.drizzlepal.domains.auth.application.authorization;

public class ResourceAccessResult {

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
