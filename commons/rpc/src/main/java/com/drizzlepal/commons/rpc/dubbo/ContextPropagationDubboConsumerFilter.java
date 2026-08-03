package com.drizzlepal.commons.rpc.dubbo;

import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.Filter;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.drizzlepal.commons.logging.TraceId;
import com.drizzlepal.commons.security.AuthorizationHeaderUtils;

import jakarta.servlet.http.HttpServletRequest;

@Activate(group = CommonConstants.CONSUMER, order = Integer.MIN_VALUE)
public class ContextPropagationDubboConsumerFilter implements Filter {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        String traceId = TraceId.getOrCreate();
        String authorization = currentAuthorizationHeader();
        RpcContext.getClientAttachment().setAttachment(TraceId.HTTP_HEADER, traceId);
        if (authorization != null) {
            RpcContext.getClientAttachment().setAttachment(AuthorizationHeaderUtils.HTTP_HEADER, authorization);
        }
        try {
            return invoker.invoke(invocation);
        } finally {
            RpcContext.getClientAttachment().removeAttachment(TraceId.HTTP_HEADER);
            RpcContext.getClientAttachment().removeAttachment(AuthorizationHeaderUtils.HTTP_HEADER);
        }
    }

    private String currentAuthorizationHeader() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            if (request != null) {
                return request.getHeader(AuthorizationHeaderUtils.HTTP_HEADER);
            }
        }
        return RpcContext.getServerAttachment().getAttachment(AuthorizationHeaderUtils.HTTP_HEADER);
    }

}
