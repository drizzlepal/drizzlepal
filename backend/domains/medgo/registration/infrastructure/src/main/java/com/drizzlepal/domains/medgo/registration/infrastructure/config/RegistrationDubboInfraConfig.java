package com.drizzlepal.domains.medgo.registration.infrastructure.config;

import java.util.List;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.common.infrastructure.config.DubboReferenceBeanBuilders;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.medgo.shift.api.ShiftRpcApi;

import static com.drizzlepal.domains.common.infrastructure.config.DubboReferenceBeanBuilders.method;

/**
 * registration 子域跨服务 Dubbo 消费装配：仅微服务形态生效（单体形态注入同进程的 shift 门面实现）。
 *
 * <p>
 * 占号/释放是关键非幂等写操作：不配 Mock、接口级 retries=0，失败异常上抛由调用方提示重试；
 * 查询方法 {@code findByShiftId} 按 id 查询幂等，方法级放开重试。
 * </p>
 */
@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.medgo.registration")
public class RegistrationDubboInfraConfig implements InfrastructureConfig {

    @Bean("shiftApiService")
    public ReferenceBean<ShiftRpcApi> shiftApiService() {
        return DubboReferenceBeanBuilders.ref(ShiftRpcApi.class, 3000, 0, "failover", null,
                List.of(method("findByShiftId", 1500, 1, null)));
    }

    @Bean("authApiService")
    public ReferenceBean<AuthRpcApi> authApiService() {
        // 授权读必得数据:失败抛异常走统一错误响应,禁止空值降级误判为无权限/放行
        return DubboReferenceBeanBuilders.ref(AuthRpcApi.class, 1500, 1, "failover");
    }

}
