package com.drizzlepal.commons.logging.sink;

import java.lang.annotation.Annotation;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.dubbo.common.utils.ClassUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.logging.TraceLogRecord;
import com.drizzlepal.commons.logging.TraceLogRequestRecord;
import com.drizzlepal.commons.logging.annotation.AuditLog;
import com.drizzlepal.commons.logging.annotation.TraceLog;

import io.swagger.v3.oas.annotations.Operation;

@Aspect
@Component
public class LogAspect {

    private RecordPolicyChecker recordPolicyChecker;

    public LogAspect(RecordPolicyChecker recordPolicyChecker) {
        this.recordPolicyChecker = recordPolicyChecker;
    }

    @Pointcut("@annotation(traceLog)")
    public void traceLog(TraceLog traceLog) {}

    @Pointcut("@annotation(auditLog)")
    public void auditLog(AuditLog auditLog) {}

    @Around("traceLog(traceLog)")
    public Object around(ProceedingJoinPoint pjp, TraceLog traceLog) throws Throwable {
        Signature signature = pjp.getSignature();
        String traceCode = signature.toLongString();
        MethodSignature methodSignature = (MethodSignature) signature;
        String traceDesc = "";
        Annotation[] annotations = methodSignature.getMethod().getAnnotations();
        for (Annotation annotation : annotations) {
            if (annotation.annotationType().getName().equals(Operation.class.getName())) {
                Operation operation = (Operation) annotation;
                traceDesc = operation.summary();
                break;
            }
        }
        String[] names = methodSignature.getParameterNames(); // 需要编译时带 -parameters,否则可能为 null
        Object[] values = pjp.getArgs();
        Map<String, Object> params = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i++) {
            params.put(names != null ? names[i] : "arg" + i, values[i]);
        }
        TraceLogRequestRecord requestRecord = tryGetTraceLogRequestRecord(pjp);
        long start = System.currentTimeMillis();
        try {
            return pjp.proceed();
        } catch (Throwable e) {
            throw e;
        } finally {
            if (recordPolicyChecker.shouldRecord(traceLog, signature)) {
                LogUtils.trace(JSON.toJSONString(new TraceLogRecord(System.currentTimeMillis() - start, traceCode,
                        traceDesc, params, requestRecord)));
            }
        }
    }

    private static final boolean SERVLET_PRESENT = ClassUtils.isPresent("jakarta.servlet.http.HttpServletRequest",
            LogAspect.class.getClassLoader());
    private static final boolean DUBBO_PRESENT = ClassUtils.isPresent("org.apache.dubbo.rpc.RpcContext",
            LogAspect.class.getClassLoader());

    private TraceLogRequestRecord tryGetTraceLogRequestRecord(ProceedingJoinPoint pjp) {
        try {
            TraceLogRequestRecord record = null;
            if (SERVLET_PRESENT) {
                record = HttpRecordReader.read(); // 无请求上下文返回 null
            }
            if (record == null && DUBBO_PRESENT) {
                record = DubboRecordReader.read(pjp); // 非 Dubbo 调用返回 null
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
        return new TraceLogRequestRecord(uri, "LOCAL-FAKE", Collections.emptyMap());
    }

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
