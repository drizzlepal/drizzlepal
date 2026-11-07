package com.drizzlepal.commons.rpc.dubbo;

import static org.apache.dubbo.common.constants.LoggerCodeConstants.CONFIG_FILTER_VALIDATION_EXCEPTION;

import java.lang.reflect.Method;

import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.common.extension.DisableInject;
import org.apache.dubbo.common.logger.ErrorTypeAwareLogger;
import org.apache.dubbo.common.logger.LoggerFactory;
import org.apache.dubbo.common.utils.ReflectUtils;
import org.apache.dubbo.common.utils.StringUtils;
import org.apache.dubbo.rpc.Filter;
import org.apache.dubbo.rpc.Invocation;
import org.apache.dubbo.rpc.Invoker;
import org.apache.dubbo.rpc.Result;
import org.apache.dubbo.rpc.RpcContext;
import org.apache.dubbo.rpc.RpcException;
import org.apache.dubbo.rpc.service.GenericService;
import org.apache.dubbo.rpc.support.RpcUtils;

import com.drizzlepal.commons.logging.LogUtils;

/**
 * 自定义 Dubbo Provider 异常过滤器：复用默认 ExceptionFilter 的大部分行为，但保留 drizzlepal 业务异常原样透出，
 * 避免被字符串化为 RuntimeException 后让调用方无法按分层异常语义处理。
 */
@Activate(group = CommonConstants.PROVIDER)
public class DrizzlepalExceptionFilter implements Filter, Filter.Listener {

    /**
     * drizzlepal 业务包名前缀，用于判断异常类是否属于 drizzlepal 业务异常并原样透出
     */
    private static final String DRIZZLEPAL_PACKAGE_PREFIX = "com.drizzlepal.";

    /**
     * 当前类的 Dubbo 错误类型感知日志记录器，用于记录提供方未声明或未捕获的异常
     */
    private ErrorTypeAwareLogger logger = LoggerFactory.getErrorTypeAwareLogger(DrizzlepalExceptionFilter.class);

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        return invoker.invoke(invocation);
    }

    @Override
    public void onResponse(Result appResponse, Invoker<?> invoker, Invocation invocation) {
        if (appResponse.hasException() && GenericService.class != invoker.getInterface()) {
            try {
                Throwable exception = appResponse.getException();
                if (!(exception instanceof RuntimeException) && exception instanceof Exception) {
                    return;
                }
                try {
                    Method method = invoker.getInterface().getMethod(RpcUtils.getMethodName(invocation),
                            invocation.getParameterTypes());
                    for (Class<?> exceptionClass : method.getExceptionTypes()) {
                        if (exception.getClass().equals(exceptionClass)) {
                            return;
                        }
                    }
                } catch (NoSuchMethodException e) {
                    return;
                }
                if (shouldPreserve(exception)) {
                    LogUtils.error(exception, "Dubbo 提供方处理已知异常");
                    return;
                }
                logger.error(CONFIG_FILTER_VALIDATION_EXCEPTION, "", "",
                        "Got unchecked and undeclared exception which called by "
                                + RpcContext.getServiceContext().getRemoteHost() + ". service: "
                                + invoker.getInterface().getName() + ", method: " + RpcUtils.getMethodName(invocation)
                                + ", exception: " + exception.getClass().getName() + ": " + exception.getMessage(),
                        exception);
                String serviceFile = ReflectUtils.getCodeBase(invoker.getInterface());
                String exceptionFile = ReflectUtils.getCodeBase(exception.getClass());
                if (serviceFile == null || exceptionFile == null || serviceFile.equals(exceptionFile)) {
                    return;
                }
                String className = exception.getClass().getName();
                if (className.startsWith("java.") || className.startsWith("javax.")
                        || className.startsWith("jakarta.")) {
                    return;
                }
                if (exception instanceof RpcException) {
                    return;
                }
                appResponse.setException(new RuntimeException(StringUtils.toString(exception)));
            } catch (Throwable e) {
                logger.warn(CONFIG_FILTER_VALIDATION_EXCEPTION, "", "",
                        "Fail to DrizzlepalExceptionFilter when called by "
                                + RpcContext.getServiceContext().getRemoteHost() + ". service: "
                                + invoker.getInterface().getName() + ", method: " + RpcUtils.getMethodName(invocation)
                                + ", exception: " + e.getClass().getName() + ": " + e.getMessage(),
                        e);
            }
        }
    }

    @Override
    public void onError(Throwable e, Invoker<?> invoker, Invocation invocation) {
        logger.error(CONFIG_FILTER_VALIDATION_EXCEPTION, "", "",
                "Got unchecked and undeclared exception which called by "
                        + RpcContext.getServiceContext().getRemoteHost() + ". service: "
                        + invoker.getInterface().getName() + ", method: " + RpcUtils.getMethodName(invocation)
                        + ", exception: " + e.getClass().getName() + ": " + e.getMessage(),
                e);
    }

    private boolean shouldPreserve(Throwable exception) {
        return exception.getClass().getName().startsWith(DRIZZLEPAL_PACKAGE_PREFIX);
    }

    @DisableInject
    void mockLogger(ErrorTypeAwareLogger logger) {
        this.logger = logger;
    }

}
