package com.drizzlepal.commons.rpc.dubbo;

import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.Filter;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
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
        DubboAttachmentContext.setClientTraceId(traceId);
        if (authorization != null) {
            DubboAttachmentContext.setClientAuthorization(authorization);
        }
        try {
            return invoker.invoke(invocation);
        } finally {
            DubboAttachmentContext.clearClientContext();
        }
    }

    private String currentAuthorizationHeader() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            if (request != null) {
                return request.getHeader(AuthorizationHeaderUtils.HTTP_HEADER);
            }
        }
        return DubboAttachmentContext.getServerAuthorization();
    }

}
