package com.drizzlepal.commons.gateway.util;

import com.drizzlepal.commons.logging.LogUtils;

public class GatewayLogUtils {

    public static void trace(long start) {
        doTraceLog(System.currentTimeMillis() - start);
    }

    private static void doTraceLog(long cost) {
        LogUtils.trace(cost);
    }

}
