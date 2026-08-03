package com.drizzlepal.commons.filter.dubbo;

import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.Filter;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;

import com.drizzlepal.commons.filter.web.AuthorizationHeaderContext;
import com.drizzlepal.commons.logging.TraceId;

/**
 * Dubbo 消费端上下文透传过滤器：将当前线程中的 traceId 与 Authorization 头写入附件，便于下游服务继续使用。
 */
@Activate(group = CommonConstants.CONSUMER, order = Integer.MIN_VALUE)
public class ContextPropagationDubboConsumerFilter implements Filter {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        String traceId = TraceId.getOrCreate();
        String authorization = AuthorizationHeaderContext.get();
        RpcContext.getClientAttachment().setAttachment(TraceId.HTTP_HEADER, traceId);
        if (authorization != null) {
            RpcContext.getClientAttachment().setAttachment(AuthorizationHeaderContext.HTTP_HEADER, authorization);
        }
        try {
            return invoker.invoke(invocation);
        } finally {
            RpcContext.getClientAttachment().removeAttachment(TraceId.HTTP_HEADER);
            RpcContext.getClientAttachment().removeAttachment(AuthorizationHeaderContext.HTTP_HEADER);
        }
    }

}
