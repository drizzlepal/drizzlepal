package com.drizzlepal.commons.rpc.dubbo;

import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.Filter;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcException;

import com.drizzlepal.commons.logging.TraceId;

@Activate(group = CommonConstants.PROVIDER, order = Integer.MIN_VALUE)
public class ContextPropagationDubboProviderFilter implements Filter {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        String traceId = normalizeTraceId(invocation.getAttachment(TraceId.HTTP_HEADER));
        return TraceId.withTraceId(traceId, () -> invoker.invoke(invocation));
    }

    private String normalizeTraceId(String traceId) {
        return traceId == null || traceId.trim().isEmpty() ? TraceId.generate() : traceId;
    }

}
