package com.drizzlepal.commons.gateway.util;

import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.LogUtils;

public class GatewayLogUtils {

    /**
     * Trace log
     *
     * @param start time
     */
    public static void trace(long start) {
        LogContext.setGatewayFlag(true);
        LogUtils.trace(start);
    }

}
