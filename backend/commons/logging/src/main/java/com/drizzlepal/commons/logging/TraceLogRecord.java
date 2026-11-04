package com.drizzlepal.commons.logging;

import java.util.Map;

public record TraceLogRecord(String traceCode, String traceDesc, Map<String, Object> params,
        TraceLogRequestRecord requestRecord) {

}
