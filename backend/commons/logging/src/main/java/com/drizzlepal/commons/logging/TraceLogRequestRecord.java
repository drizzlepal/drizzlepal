package com.drizzlepal.commons.logging;

public record TraceLogRequestRecord(String uri, java.util.Map<String, Object> headers, Boolean isDubboRpc) {

}
