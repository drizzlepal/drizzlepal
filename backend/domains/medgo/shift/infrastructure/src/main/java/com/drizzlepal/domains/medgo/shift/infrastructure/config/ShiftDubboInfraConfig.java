package com.drizzlepal.domains.medgo.shift.infrastructure.config;

import org.apache.dubbo.config.spring.ReferenceBean;
import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.common.infrastructure.config.DubboReferenceBeanBuilders;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.medgo.shift.infrastructure.dubbo.mock.StaffingRpcApiMock;
import com.drizzlepal.domains.medgo.staffing.api.StaffingRpcApi;

/**
 * shift 子域跨服务 Dubbo 消费装配：仅微服务形态生效（单体形态注入同进程的 staffing 门面实现）。
 */
@Configuration
@Profile("microservice")
@EnableDubbo(scanBasePackages = "com.drizzlepal.domains.medgo.shift")
public class ShiftDubboInfraConfig implements InfrastructureConfig {

    @Bean("staffingApiService")
    public ReferenceBean<StaffingRpcApi> staffingApiService() {
        // 科室医生展示读可降级:findDoctor 返回 null 与"医生不存在"领域语义一致,调用方走 DoctorNotFound 流程
        return DubboReferenceBeanBuilders.ref(StaffingRpcApi.class, 1500, 1, "failover",
                StaffingRpcApiMock.class.getName());
    }

    @Bean("authApiService")
    public ReferenceBean<AuthRpcApi> authApiService() {
        // 授权读必得数据:失败抛异常走统一错误响应,禁止空值降级误判为无权限/放行
        return DubboReferenceBeanBuilders.ref(AuthRpcApi.class, 1500, 1, "failover");
    }

}
