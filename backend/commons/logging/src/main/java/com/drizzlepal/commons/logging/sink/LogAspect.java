package com.drizzlepal.commons.logging.sink;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.lang.annotation.Annotation;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamSource;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

import com.alibaba.fastjson2.JSON;
import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.TraceLogRequestRecord;
import com.drizzlepal.commons.logging.annotation.AuditLog;
import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.AccessToken;
import com.drizzlepal.commons.security.TokenContext;

import io.swagger.v3.oas.annotations.Operation;

@Aspect
@Component
public class LogAspect {

    /** 操作审计策略检查器，用于判断是否应记录操作审计日志。 */
    private RecordPolicyChecker recordPolicyChecker;

    /** 是否跳过只读请求（GET/HEAD/OPTIONS）的操作审计；默认开启，避免前端轮询/普通查询刷爆审计日志。 */
    private final boolean skipReadMethodTrace;

    /**
     * 构造日志切面（默认跳过只读请求的操作审计）。
     *
     * @param recordPolicyChecker 操作审计策略检查器
     */
    public LogAspect(RecordPolicyChecker recordPolicyChecker) {
        this(recordPolicyChecker, true);
    }

    /**
     * 构造日志切面。
     *
     * @param recordPolicyChecker 操作审计策略检查器
     * @param skipReadMethodTrace 是否跳过只读请求（GET/HEAD/OPTIONS）的操作审计
     */
    @Autowired
    public LogAspect(RecordPolicyChecker recordPolicyChecker,
            @Value("${drizzlepal.logging.trace.skip-read-method:true}") boolean skipReadMethodTrace) {
        this.recordPolicyChecker = recordPolicyChecker;
        this.skipReadMethodTrace = skipReadMethodTrace;
        LogUtils.info("=====================日志切面已启动=====================");
    }

    /**
     * TraceLog 切入点：拦截标注 {@link TraceLog} 的方法。
     *
     * @param traceLog 方法上的 TraceLog 注解
     */
    @Pointcut("@annotation(traceLog)")
    public void traceLog(TraceLog traceLog) {}

    /**
     * AuditLog 切入点：拦截标注 {@link AuditLog} 的方法。
     *
     * @param auditLog 方法上的 AuditLog 注解
     */
    @Pointcut("@annotation(auditLog)")
    public void auditLog(AuditLog auditLog) {}

    /**
     * 环绕通知：拦截标注 {@link TraceLog} 的方法，采集请求参数、接口描述与 RPC URI 等上下文信息，
     * 并记录接口追踪日志。序列化失败不影响业务，也不对异常自行记录日志（避免被自身 Appender 递归采集）。
     *
     * @param pjp      切入点
     * @param traceLog 方法上的 {@link TraceLog} 注解
     * @return 被拦截方法的返回值
     * @throws Throwable 被拦截方法抛出的异常
     */
    @Around("traceLog(traceLog)")
    public Object around(ProceedingJoinPoint pjp, TraceLog traceLog) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            if (traceLog.recordResult()) {
                Object result = pjp.proceed();
                LogContext.setResult(JSON.toJSONString(result));
                return result;
            } else {
                return pjp.proceed();
            }
        } catch (Throwable e) {
            LogContext.setErrorCode(e.getClass().getSimpleName());
            throw e;
        } finally {
            if (!skipReadMethodTrace || !isReadMethod()) {
                recordTrace(pjp, traceLog, start);
            }
        }
    }

    /**
     * 采集请求上下文并记录操作审计；只读请求与命中 {@link RecordPolicy#NEVER} 的方法直接跳过。
     *
     * @param pjp      切入点
     * @param traceLog 方法上的 {@link TraceLog} 注解
     * @param start    方法开始时间
     */
    private void recordTrace(ProceedingJoinPoint pjp, TraceLog traceLog, long start) {
        Signature signature = pjp.getSignature();
        if (recordPolicyChecker.shouldRecord(traceLog, signature)) {
            MethodSignature methodSignature = (MethodSignature) signature;
            try {
                String[] names = methodSignature.getParameterNames(); // 需要编译时带 -parameters,否则可能为 null
                Object[] values = pjp.getArgs();
                Map<String, Object> params = new LinkedHashMap<>();
                for (int i = 0; i < values.length; i++) {
                    Object value = sanitizeParam(values[i]);
                    params.put(names != null ? names[i] : "arg" + i, value);
                }
                LogContext.setInterfaceParams(params);
                LogContext.setInterfaceCode(signature.toString());
                Annotation[] annotations = methodSignature.getMethod().getAnnotations();
                boolean hasOperationAnnotation = false;
                for (Annotation annotation : annotations) {
                    if (annotation.annotationType().getName().equals(Operation.class.getName())) {
                        Operation operation = (Operation) annotation;
                        hasOperationAnnotation = true;
                        LogContext.setInterfaceDesc(operation.summary());
                        break;
                    }
                }
                if (!hasOperationAnnotation) {
                    LogContext.setInterfaceDesc("内部调用");
                }
                TraceLogRequestRecord requestRecord = tryGetTraceLogRequestRecord(pjp, hasOperationAnnotation);
                LogContext.setRpcUri(requestRecord.getUri());
                LogContext.setHeaders(requestRecord.getHeaders());
                AccessToken accessToken = TokenContext.get();
                if (accessToken != null) {
                    LogContext.setUserId(accessToken.getUserId());
                    LogContext.setUsername(accessToken.getUsername());
                } else {
                    LogContext.setUserId("-");
                    LogContext.setUsername("-");
                }
                LogUtils.trace(start);
            } catch (Throwable ignored) {
                // 序列化失败不能影响业务,也不要在这里打日志(避免被自己的 Appender 递归采集)
            }
        }
    }

    /** 判断当前请求是否为只读方法（GET/HEAD/OPTIONS）。 */
    private static boolean isReadMethod() {
        return LogContext.getHttpMethod()
                .map(method -> "GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method)
                        || "OPTIONS".equalsIgnoreCase(method))
                .orElse(false);
    }

    /**
     * 过滤不可安全序列化的方法参数：Servlet 请求/响应、流对象、Spring 流式资源。 fastjson2 反射序列化
     * RequestFacade 会调用 getAsyncContext() 等非法方法抛异常， 且异常发生在切面 finally 块内会造成业务请求
     * 500，必须原地替换为占位描述。
     *
     * @param value 原始参数值
     * @return 可安全序列化的值；不可序列化时返回类型描述占位符
     */
    private static Object sanitizeParam(Object value) {
        if (value == null) {
            return null;
        }
        if (isUnsafeParam(value)) {
            return "[跳过不可序列化参数:" + value.getClass().getSimpleName() + "]";
        }
        return value;
    }

    private static boolean isUnsafeParam(Object value) {
        if (value instanceof InputStream || value instanceof OutputStream || value instanceof Reader
                || value instanceof Writer) {
            return true;
        }
        if (value instanceof InputStreamSource) { // 涵盖 MultipartFile 等 Spring 流式资源
            return true;
        }
        // Tomcat RequestFacade 等实现在 org.apache.catalina 包下，仅实现 jakarta.servlet 接口，
        // 因此不能按类自身包名判断，必须沿类/接口层级检查是否为 Servlet 类型
        ArrayDeque<Class<?>> pending = new ArrayDeque<>();
        pending.push(value.getClass());
        while (!pending.isEmpty()) {
            Class<?> current = pending.pop();
            if (current == null || current == Object.class) {
                continue;
            }
            String name = current.getName();
            if (name.startsWith("jakarta.servlet.") || name.startsWith("javax.servlet.")) {
                return true;
            }
            if (current.getSuperclass() != null) {
                pending.push(current.getSuperclass());
            }
            for (Class<?> iface : current.getInterfaces()) {
                pending.push(iface);
            }
        }
        return false;
    }

    /** 是否存在 Servlet 容器类（jakarta.servlet.http.HttpServletRequest）。 */
    private static final boolean SERVLET_PRESENT = ClassUtils.isPresent("jakarta.servlet.http.HttpServletRequest",
            LogAspect.class.getClassLoader());
    /** 是否存在 Dubbo 类（org.apache.dubbo.rpc.RpcContext）。 */
    private static final boolean DUBBO_PRESENT = ClassUtils.isPresent("org.apache.dubbo.rpc.RpcContext",
            LogAspect.class.getClassLoader());

    private TraceLogRequestRecord tryGetTraceLogRequestRecord(ProceedingJoinPoint pjp, boolean isMappingMethod) {
        try {
            TraceLogRequestRecord record = null;
            if (!isMappingMethod && DUBBO_PRESENT) {
                record = DubboRecordReader.read(pjp); // 非 Dubbo 调用返回 null
            }
            if (record == null && SERVLET_PRESENT) {
                record = HttpRecordReader.read(); // 无请求上下文返回 null
            }
            if (record != null) {
                return record;
            }
        } catch (Throwable ignored) {
            // 采集失败不能影响业务,也不要在这里打日志(避免被自己的 Appender 递归采集)
        }
        return fallbackRecord(pjp);
    }

    /** 兜底:既不是 HTTP 也不是 Dubbo,用方法签名描述 */
    private TraceLogRequestRecord fallbackRecord(ProceedingJoinPoint pjp) {
        String uri = pjp.getSignature().getDeclaringTypeName() + "#" + pjp.getSignature().getName();
        return new TraceLogRequestRecord(uri, Collections.emptyMap(), false);
    }

    /**
     * 环绕通知：拦截标注 {@link AuditLog} 的方法，记录操作审计日志。
     *
     * @param pjp      切入点
     * @param auditLog 方法上的 {@link AuditLog} 注解
     * @return 被拦截方法的返回值
     * @throws Throwable 被拦截方法抛出的异常
     */
    @Around("auditLog(auditLog)")
    public Object around(ProceedingJoinPoint pjp, AuditLog auditLog) throws Throwable {
        try {
            return pjp.proceed();
        } catch (Throwable e) {
            throw e;
        } finally {
            LogUtils.audit("{} {}", pjp.getSignature().toLongString(), pjp.getSignature().getName());
        }
    }

}
