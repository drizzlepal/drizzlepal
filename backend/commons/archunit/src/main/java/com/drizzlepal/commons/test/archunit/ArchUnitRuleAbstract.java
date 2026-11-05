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

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ArchUnitRuleAbstract {

    static final Set<String> LAYERS = new LinkedHashSet<>(
            List.of("domain", "application", "infrastructure", "api", "bootstrap"));

    static final String DOMAINS_PREFIX = "com.drizzlepal.domains.";

    /**
     * 包所在的位置。
     *
     * @param domain
     *        领域路径，如 content 或 workflow.engine
     * @param layer
     *        所属层
     * @param path
     *        从层名开始的相对路径，如 domain.model.aggregate
     */
    record Location(String domain, String layer, String path) { }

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

    static DescribedPredicate<JavaClass> inLayer(String... layers) {
        Set<String> set = Set.of(layers);
        return DescribedPredicate.describe("位于 " + set + " 层", c -> {
            Location loc = locate(c.getPackageName());
            return loc != null && set.contains(loc.layer());
        });
    }

    static String API_INTERFACE = "com.drizzlepal.domains.common.api.RpcApi";
    static String API_COMMAND_INTERFACE = "com.drizzlepal.domains.common.api.command.RpcApiCommand";
    static String API_RESULT_INTERFACE = "com.drizzlepal.domains.common.api.result.RpcApiResult";

    static String APPLICATION_SERVICE_INTERFACE = "com.drizzlepal.domains.common.application.service.ApplicationService";
    static String APPLICATION_DTO_INTERFACE = "com.drizzlepal.domains.common.application.dto.ApplicationDto";
    static String APPLICATION_EXCEPTION_INTERFACE = "com.drizzlepal.domains.common.application.exception.ApplicationException";
    static String APPLICATION_PORT_INTERFACE = "com.drizzlepal.domains.common.application.port.ApplicationPort";
    static String APPLICATION_ASSEMBLER_INTERFACE = "com.drizzlepal.domains.common.application.assembler.ApplicationAssembler";
    static String APPLICATION_MODEL_INTERFACE = "com.drizzlepal.domains.common.application.model.ApplicationModel";

    static String DOMAIN_AGGREGATE_INTERFACE = "com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate";
    static String DOMAIN_ENTITY_INTERFACE = "com.drizzlepal.domains.common.domain.model.DomainEntity";
    static String DOMAIN_VALUEOBJECT_INTERFACE = "com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject";
    static String DOMAIN_ENUMS_INTERFACE = "com.drizzlepal.domains.common.domain.model.enums.DomainEnum";
    static String DOMAIN_EXCEPTION_INTERFACE = "com.drizzlepal.domains.common.domain.exception.DomainException";
    static String DOMAIN_PORT_INTERFACE = "com.drizzlepal.domains.common.domain.port.DomainPort";
    static String DOMAIN_REPOSITORY_INTERFACE = "com.drizzlepal.domains.common.domain.repository.DomainRepository";
    static String DOMAIN_SERVICE_INTERFACE = "com.drizzlepal.domains.common.domain.service.DomainService";

    static final String INFRASTRUCTURE_API = "com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi";
    static final String INFRASTRUCTURE_ASSEMBLER = "com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler";
    static final String INFRASTRUCTURE_CONFIG = "com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig";
    static final String INFRASTRUCTURE_CONTROLLER = "com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController";
    static final String INFRASTRUCTURE_CONTROLLER_REQUEST = "com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest";
    static final String INFRASTRUCTURE_CONTROLLER_RESPONSE = "com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse";
    static final String INFRASTRUCTURE_MOCK = "com.drizzlepal.domains.common.infrastructure.dubbo.RpcApiMock";
    static final String INFRASTRUCTURE_EXCEPTION_CLASS = "com.drizzlepal.domains.common.domain.exception.InfrastructureException";
    static final String INFRASTRUCTURE_PERSISTENCE_DATAOBJECT = "com.drizzlepal.domains.common.infrastructure.persistence.dataobject.InfrastructureDataObject";
    static final String INFRASTRUCTURE_PERSISTENCE_MAPPER = "com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper";
    static final String INFRASTRUCTURE_PERSISTENCE_REPOSITORY = "com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository";
    static final String INFRASTRUCTURE_PERSISTENCE_PORT = "com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort";

    static Set<String> archInterfaces() {
        return Set.of(API_INTERFACE, INFRASTRUCTURE_CONFIG, INFRASTRUCTURE_CONTROLLER);
    }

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

    static void checkMatched(JavaClass clazz, ConditionEvents events, AtomicReference<String> isMatched) {
        if (isMatched.get() != null) {
            events.add(SimpleConditionEvent.violated(clazz,
                    "非法的类，同时继承多个基础接口或者类：" + clazz.getName() + " and " + isMatched.get()));
        } else {
            isMatched.set(clazz.getName());
        }
    }
}
