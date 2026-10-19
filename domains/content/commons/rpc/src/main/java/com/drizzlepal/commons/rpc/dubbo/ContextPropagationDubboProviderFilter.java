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
        String traceId = normalizeTraceId(DubboAttachmentContext.getInvocationTraceId(invocation));
        String authorization = DubboAttachmentContext.getInvocationAuthorization(invocation);
        return TraceId.withTraceId(traceId, () -> {
            bindAuthorization(authorization);
            try {
                return invoker.invoke(invocation);
            } finally {
                clearAuthorization();
            }
        });
    }

    private String normalizeTraceId(String traceId) {
        return traceId == null || traceId.trim().isEmpty() ? TraceId.generate() : traceId;
    }

    private void bindAuthorization(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            return;
        }
        DubboAttachmentContext.setServiceAuthorization(authorization);
        DubboAttachmentContext.setServerAuthorization(authorization);
    }

    private void clearAuthorization() {
        DubboAttachmentContext.clearProviderContext();
    }

}
