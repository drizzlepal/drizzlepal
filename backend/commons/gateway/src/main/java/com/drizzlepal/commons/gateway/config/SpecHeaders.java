package com.drizzlepal.commons.gateway.config;

import com.drizzlepal.commons.logging.TraceId;

public class SpecHeaders {

    public static final String DEVICE_ID = "X-Device-Id";
    public static final String USER_AGENT = "User-Agent";
    public static final String CLIENT_IP = "X-Forwarded-For";
    public static final String TRACE_ID = TraceId.HTTP_HEADER;

}
