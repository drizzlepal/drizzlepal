package com.drizzlepal.domains.common.infrastructure.config;

import java.util.List;

import org.apache.dubbo.config.MethodConfig;
import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.reference.ReferenceBeanBuilder;

/**
 * Dubbo 消费端 ReferenceBean 统一构建工具：收敛 timeout/retries/cluster/mock 必配项。
 *
 * <p>
 * 契约（舍弃 Dubbo 默认值，全部显式声明）：请求 Reference 一律 {@code check=false}（启动不检查提供方），
 * 超时/重试/集群容错按消费方接口性质显式设置；写操作 {@code retries=0} 且不配 mock（异常上抛由调用方兜底），
 * 读操作按授权（必得数据，无 mock）与展示（可降级空值，配 mock）分级。
 * </p>
 */
public final class DubboReferenceBeanBuilders {

    private DubboReferenceBeanBuilders() {
    }

    /**
     * 构建基础 ReferenceBean：显式设置 check=false 与必配的 timeout/retries/cluster。
     *
     * @param <T>           Dubbo 接口类型
     * @param interfaceClass Dubbo 接口
     * @param timeoutMs     调用超时（毫秒），应为 null 则不覆盖全局默认
     * @param retries       失败重试次数（写接口必须为 0）
     * @param cluster       集群容错策略（failover/failfast/failsafe/failback）
     * @return ReferenceBean
     */
    public static <T> ReferenceBean<T> ref(Class<T> interfaceClass, Integer timeoutMs, Integer retries,
            String cluster) {
        return ref(interfaceClass, timeoutMs, retries, cluster, null);
    }

    /**
     * 构建带降级 Mock 的 ReferenceBean。
     *
     * <p>
     * mock 仅在 RPC 层失败（超时/无提供者/网络异常，即 {@code RpcException}）时生效；
     * provider 抛出的业务异常经 {@code drizzlepalExceptionFilter} 原样回传，不触发 mock。
     * mock 用全类名方式引用（要求 Mock 类实现该接口且有无参构造，由 Dubbo 反射创建，非 Spring Bean）；
     * 传 null 表示不配 mock（授权/写操作调用方应传 null 走 fail-closed/异常上抛路径）。
     * </p>
     *
     * @param <T>           Dubbo 接口类型
     * @param interfaceClass Dubbo 接口
     * @param timeoutMs     调用超时（毫秒）
     * @param retries       失败重试次数
     * @param cluster       集群容错策略
     * @param mock          Mock 类全类名，或 {@code fail:return null} / {@code force:return null} 表达式；null 则不配
     * @return ReferenceBean
     */
    public static <T> ReferenceBean<T> ref(Class<T> interfaceClass, Integer timeoutMs, Integer retries,
            String cluster, String mock) {
        return ref(interfaceClass, timeoutMs, retries, cluster, mock, null);
    }

    /**
     * 构建带方法级差异配置的 ReferenceBean（例如读方法 retries&gt;0 而写方法保持 0）。
     *
     * @param <T>            Dubbo 接口类型
     * @param interfaceClass Dubbo 接口
     * @param timeoutMs      接口级调用超时（毫秒）
     * @param retries        接口级失败重试次数
     * @param cluster        接口级集群容错策略
     * @param mock           Mock 类全类名或降级表达式；null 则不配
     * @param methods        方法级覆盖配置（name/timeout/retries/mock 等），null 则不配
     * @return ReferenceBean
     */
    public static <T> ReferenceBean<T> ref(Class<T> interfaceClass, Integer timeoutMs, Integer retries,
            String cluster, String mock, List<MethodConfig> methods) {
        ReferenceBeanBuilder builder = new ReferenceBeanBuilder();
        builder.setInterface(interfaceClass);
        builder.setCheck(false);
        if (timeoutMs != null) {
            builder.setTimeout(timeoutMs);
        }
        if (retries != null) {
            builder.setRetries(retries);
        }
        if (cluster != null) {
            builder.setCluster(cluster);
        }
        if (mock != null) {
            builder.setMock(mock);
        }
        if (methods != null && !methods.isEmpty()) {
            builder.setMethods(methods);
        }
        return builder.build();
    }

    /**
     * 构建方法级配置：按方法覆盖 timeout/retries（mock 同理可按方法降级）。
     *
     * @param name      方法名（与服务接口方法名一致）
     * @param timeoutMs 该方法超时（毫秒），null 则不覆盖接口级配置
     * @param retries   该方法重试次数，null 则不覆盖接口级配置
     * @param mock      该方法降级 Mock 表达式或全类名，null 则不覆盖接口级配置
     * @return MethodConfig
     */
    public static MethodConfig method(String name, Integer timeoutMs, Integer retries, String mock) {
        MethodConfig methodConfig = new MethodConfig();
        methodConfig.setName(name);
        if (timeoutMs != null) {
            methodConfig.setTimeout(timeoutMs);
        }
        if (retries != null) {
            methodConfig.setRetries(retries);
        }
        if (mock != null) {
            methodConfig.setMock(mock);
        }
        return methodConfig;
    }

}
