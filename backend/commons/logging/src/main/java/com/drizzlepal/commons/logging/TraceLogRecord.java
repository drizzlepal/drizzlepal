package com.drizzlepal.commons.logging;

import java.util.Map;

public record TraceLogRecord(long costMs, String traceCode, String traceDesc, Map<String, Object> params,
        TraceLogRequestRecord requestRecord) {

}
