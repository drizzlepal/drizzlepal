package com.drizzlepal.cdc.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Debezium 外层 JSON（含 schema/payload 两个字段，schema 已 disable）。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OuterEnvelope {
    private CdcEnvelope payload;

    public CdcEnvelope getPayload() {
        return payload;
    }

    public void setPayload(CdcEnvelope payload) {
        this.payload = payload;
    }
}
