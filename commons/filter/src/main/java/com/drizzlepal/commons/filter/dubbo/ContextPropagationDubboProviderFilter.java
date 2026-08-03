package com.drizzlepal.commons.filter.dubbo;

import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.Filter;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcException;

import com.drizzlepal.commons.filter.auth.CurrentAuthenticationContext;
import com.drizzlepal.commons.filter.web.AuthorizationHeaderContext;
import com.drizzlepal.commons.logging.TraceId;

/**
 * Dubbo 提供端上下文恢复过滤器：从附件恢复 traceId 与 Authorization 到当前线程上下文。
 */
@Activate(group = CommonConstants.PROVIDER, order = Integer.MIN_VALUE)
public class ContextPropagationDubboProviderFilter implements Filter {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        String traceId = normalizeTraceId(invocation.getAttachment(TraceId.HTTP_HEADER));
        String authorization = invocation.getAttachment(AuthorizationHeaderContext.HTTP_HEADER);
        return AuthorizationHeaderContext.withAuthorization(authorization, () -> CurrentAuthenticationContext
                .withAuthentication(null, () -> TraceId.withTraceId(traceId, () -> invoker.invoke(invocation))));
    }

    private String normalizeTraceId(String traceId) {
        return traceId == null || traceId.trim().isEmpty() ? TraceId.generate() : traceId;
    }

}
