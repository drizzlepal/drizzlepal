package com.drizzlepal.commons.test.archunit;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import lombok.AllArgsConstructor;
import lombok.Data;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ArchUnitRuleAbstract {

    /** 各领域包所在的层名称集合（domain/application/infrastructure/api/bootstrap）。 */
    static final Set<String> LAYERS = new LinkedHashSet<>(
            List.of("domain", "application", "infrastructure", "api", "bootstrap"));

    /** 领域包前缀，用于解析包所在的领域、层与相对路径。 */
    static final String DOMAINS_PREFIX = "com.drizzlepal.domains.";

    /**
     * 包所在的位置：领域路径、所属层、从层名开始的相对路径。
     */
    @Data
    @AllArgsConstructor
    public static class Location {

        /** 领域路径，如 content 或 workflow.engine。 */
        private String domain;

        /** 所属层，如 domain/application/infrastructure。 */
        private String layer;

        /** 从层名开始的相对路径，如 domain.model.aggregate。 */
        private String path;

    }

    /**
     * 解析包所在的领域、层和相对路径。domains 之后、第一个层名之前是领域路径（至少一段）。 不在 domains 下或无法解析时返回 null。
     */
    static Location locate(String pkg) {
        if (!pkg.startsWith(DOMAINS_PREFIX)) {
            return null;
        }
        String[] seg = pkg.substring(DOMAINS_PREFIX.length()).split("\\.");
        for (int i = 0; i < seg.length; i++) {
            if (LAYERS.contains(seg[i])) {
                if (i == 0) {
                    return null;
                }
                return new Location(String.join(".", Arrays.copyOfRange(seg, 0, i)), seg[i],
                        String.join(".", Arrays.copyOfRange(seg, i, seg.length)));
            }
        }
        return null;
    }

    /**
     * 构建包层匹配断言：判断类所在的包是否属于给定层。
     *
     * @param layers 层名（如 domain/application/infrastructure/api/bootstrap）
     * @return 匹配断言
     */
    static DescribedPredicate<JavaClass> inLayer(String... layers) {
        Set<String> set = Set.of(layers);
        return DescribedPredicate.describe("位于 " + set + " 层", c -> {
            Location loc = locate(c.getPackageName());
            return loc != null && set.contains(loc.getLayer());
        });
    }

    /** API 接口基础包路径。 */
    static String API_INTERFACE = "com.drizzlepal.domains.common.api.RpcApi";
    /** API 请求命令基础包路径。 */
    static String API_COMMAND_INTERFACE = "com.drizzlepal.domains.common.api.command.RpcApiCommand";
    /** API 返回结果基础包路径。 */
    static String API_RESULT_INTERFACE = "com.drizzlepal.domains.common.api.result.RpcApiResult";

    /** 应用服务接口基础包路径。 */
    static String APPLICATION_SERVICE_INTERFACE = "com.drizzlepal.domains.common.application.service.ApplicationService";
    /** 应用层 DTO 接口基础包路径。 */
    static String APPLICATION_DTO_INTERFACE = "com.drizzlepal.domains.common.application.dto.ApplicationDto";
    /** 应用层异常接口基础包路径。 */
    static String APPLICATION_EXCEPTION_INTERFACE = "com.drizzlepal.domains.common.application.exception.ApplicationException";
    /** 应用层端口接口基础包路径。 */
    static String APPLICATION_PORT_INTERFACE = "com.drizzlepal.domains.common.application.port.ApplicationPort";
    /** 应用层装配器接口基础包路径。 */
    static String APPLICATION_ASSEMBLER_INTERFACE = "com.drizzlepal.domains.common.application.assembler.ApplicationAssembler";
    /** 应用层模型接口基础包路径。 */
    static String APPLICATION_MODEL_INTERFACE = "com.drizzlepal.domains.common.application.model.ApplicationModel";

    /** 领域聚合根接口基础包路径。 */
    static String DOMAIN_AGGREGATE_INTERFACE = "com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate";
    /** 领域实体接口基础包路径。 */
    static String DOMAIN_ENTITY_INTERFACE = "com.drizzlepal.domains.common.domain.model.DomainEntity";
    /** 领域值对象接口基础包路径。 */
    static String DOMAIN_VALUEOBJECT_INTERFACE = "com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject";
    /** 领域枚举接口基础包路径。 */
    static String DOMAIN_ENUMS_INTERFACE = "com.drizzlepal.domains.common.domain.model.enums.DomainEnum";
    /** 领域异常接口基础包路径。 */
    static String DOMAIN_EXCEPTION_INTERFACE = "com.drizzlepal.domains.common.domain.exception.DomainException";
    /** 领域端口接口基础包路径。 */
    static String DOMAIN_PORT_INTERFACE = "com.drizzlepal.domains.common.domain.port.DomainPort";
    /** 领域仓储接口基础包路径。 */
    static String DOMAIN_REPOSITORY_INTERFACE = "com.drizzlepal.domains.common.domain.repository.DomainRepository";
    /** 领域服务接口基础包路径。 */
    static String DOMAIN_SERVICE_INTERFACE = "com.drizzlepal.domains.common.domain.service.DomainService";

    /** 基础设施 API 接口基础包路径。 */
    static final String INFRASTRUCTURE_API = "com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi";
    /** 基础设施装配器基础包路径。 */
    static final String INFRASTRUCTURE_ASSEMBLER = "com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler";
    /** 基础设施配置基础包路径。 */
    static final String INFRASTRUCTURE_CONFIG = "com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig";
    /** 基础设施控制器基础包路径。 */
    static final String INFRASTRUCTURE_CONTROLLER = "com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController";
    /** 基础设施控制器请求基础包路径。 */
    static final String INFRASTRUCTURE_CONTROLLER_REQUEST = "com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest";
    /** 基础设施控制器响应基础包路径。 */
    static final String INFRASTRUCTURE_CONTROLLER_RESPONSE = "com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse";
    /** 基础设施 Dubbo Mock 标记接口基础包路径。 */
    static final String INFRASTRUCTURE_MOCK = "com.drizzlepal.domains.common.infrastructure.dubbo.RpcApiMock";
    /** 基础设施异常类基础包路径。 */
    static final String INFRASTRUCTURE_EXCEPTION_CLASS = "com.drizzlepal.domains.common.domain.exception.InfrastructureException";
    /** 基础设施持久化数据对象基础包路径。 */
    static final String INFRASTRUCTURE_PERSISTENCE_DATAOBJECT = "com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject";
    /** 基础设施持久化映射器基础包路径。 */
    static final String INFRASTRUCTURE_PERSISTENCE_MAPPER = "com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper";
    /** 基础设施持久化仓储基础包路径。 */
    static final String INFRASTRUCTURE_PERSISTENCE_REPOSITORY = "com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository";
    /** 基础设施持久化端口基础包路径。 */
    static final String INFRASTRUCTURE_PERSISTENCE_PORT = "com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort";

    /**
     * 获取架构规则涉及的全部接口全限定名集合。
     *
     * @return 接口全限定名集合
     */
    static Set<String> archInterfaces() {
        return Set.of(API_INTERFACE, INFRASTRUCTURE_CONFIG, INFRASTRUCTURE_CONTROLLER);
    }

    /**
     * 判断给定类是否为架构类（api 接口、infrastructure 控制器或基础架构类）。
     *
     * @param clazz 待判断的类
     * @return 是否为架构类
     */
    static boolean isArchClass(JavaClass clazz) {
        if (clazz.isInterface() && archInterfaces().contains(clazz.getFullName())) {
            return true;
        }
        if (clazz.getPackageName().endsWith(".api")
                && clazz.getInterfaces().stream().anyMatch(i -> API_INTERFACE.equals(i.getName()))) {
            return true;
        }
        if (clazz.getPackageName().endsWith(".infrastructure.controller")
                && clazz.getInterfaces().stream().anyMatch(i -> INFRASTRUCTURE_CONTROLLER.equals(i.getName()))) {
            return true;
        }
        log.error("0: " + clazz.getFullName() + " : " + clazz.getSimpleName());
        clazz.getSuperclass().ifPresent(i -> {
            log.error("1: " + i.getName() + " : " + i.getName().substring(i.getName().lastIndexOf(".") + 1));
        });
        clazz.getInterfaces().stream().forEach(i -> {
            log.error("2: " + i.getName() + " : " + i.getName().substring(i.getName().lastIndexOf(".") + 1));
        });
        clazz.getAllRawSuperclasses().forEach(i -> {
            log.error("3: " + i.getName() + " : " + i.getSimpleName());
        });
        clazz.getAllRawInterfaces().forEach(i -> {
            log.error("4: " + i.getName() + " : " + i.getSimpleName());
        });
        return false;
    }

    /**
     * 校验类是否只继承一个基础接口或类。若已匹配过其他接口则报违规；否则记录当前匹配的接口。
     *
     * @param clazz       待校验的类
     * @param events      构架事件收集器
     * @param isMatched   已匹配的基础接口或类名（原子引用）
     */
    static void checkMatched(JavaClass clazz, ConditionEvents events, AtomicReference<String> isMatched) {
        if (isMatched.get() != null) {
            events.add(SimpleConditionEvent.violated(clazz,
                    "非法的类，同时继承多个基础接口或者类：" + clazz.getName() + " and " + isMatched.get()));
        } else {
            isMatched.set(clazz.getName());
        }
    }
}
