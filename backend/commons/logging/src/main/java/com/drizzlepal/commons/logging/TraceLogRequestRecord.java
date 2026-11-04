package com.drizzlepal.commons.logging;

public record TraceLogRequestRecord(String uri, String method, java.util.Map<String, Object> headers) {

}
