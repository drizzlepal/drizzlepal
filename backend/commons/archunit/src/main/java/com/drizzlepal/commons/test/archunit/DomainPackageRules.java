package com.drizzlepal.commons.test.archunit;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

public class DomainPackageRules extends ArchUnitRuleAbstract {

    /** 领域层不得依赖外层（api/application/infrastructure/bootstrap）。 */
    @ArchTest
    static final ArchRule domain_must_not_depend_on_outer_layers = noClasses().that(inLayer("domain")).should()
            .dependOnClassesThat(inLayer("api", "application", "infrastructure", "bootstrap"))
            .because("domain 是最内层，只能依赖 commons 与本层").allowEmptyShould(true);

    /**
     * 领域层禁止依赖的技术包。与各包规范“禁止”里的描述保持一致，改动时两处同步。 若项目确实允许领域对象带 Jackson 注解，把
     * com.fasterxml.jackson.. 从这里移除，并改掉对应的规范文字。
     */
    static final List<String> FORBIDDEN_DOMAIN_PACKAGES = List.of("org.apache.ibatis..", "com.baomidou..",
            "org.hibernate..", "jakarta.persistence..", "javax.persistence..");

    /** 领域模型不依赖技术框架，需要外部能力时定义 port/repository 接口。 */
    @ArchTest
    static final ArchRule domain_must_not_use_forbidden_technology = noClasses().that(inLayer("domain")).should()
            .dependOnClassesThat().resideInAnyPackage(FORBIDDEN_DOMAIN_PACKAGES.toArray(String[]::new))
            .because("领域模型不依赖技术框架，需要外部能力时定义 port/repository 接口").allowEmptyShould(true);

    /** domain 层类约束。 */
    @ArchTest
    static final ArchRule domain_should_implement_base = classes().that()
            .resideInAPackage("com.drizzlepal.domains..domain..").and()
            .resideOutsideOfPackage("com.drizzlepal.domains.common..").should(new ArchCondition<>("domain 层类约束") {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    AtomicBoolean isAggregate = new AtomicBoolean(false);
                    AtomicBoolean isEntity = new AtomicBoolean(false);
                    AtomicBoolean isValueObject = new AtomicBoolean(false);
                    AtomicBoolean isEnums = new AtomicBoolean(false);
                    AtomicBoolean isExceptionFromSuperclass = new AtomicBoolean(false);
                    AtomicBoolean isPort = new AtomicBoolean(false);
                    AtomicBoolean isRepository = new AtomicBoolean(false);
                    AtomicBoolean isService = new AtomicBoolean(false);
                    AtomicReference<String> matchedType = new AtomicReference<>(null);
                    clazz.getAllRawInterfaces().stream().forEach(i -> {
                        if (i.getName().equals(DOMAIN_AGGREGATE_INTERFACE)) {
                            isAggregate.set(true);
                            matchedType.set(DOMAIN_AGGREGATE_INTERFACE);
                        }
                        if (i.getName().equals(DOMAIN_ENTITY_INTERFACE)) {
                            isEntity.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(DOMAIN_VALUEOBJECT_INTERFACE)) {
                            isValueObject.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(DOMAIN_ENUMS_INTERFACE)) {
                            isEnums.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(DOMAIN_PORT_INTERFACE)) {
                            isPort.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(DOMAIN_REPOSITORY_INTERFACE)) {
                            isRepository.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(DOMAIN_SERVICE_INTERFACE)) {
                            isService.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                    });
                    // DomainException 是 abstract class（非接口），getAllRawInterfaces() 取不到，
                    // 故需额外沿超类链检查，避免所有 extends DomainException 的异常类被误判。
                    clazz.getAllRawSuperclasses().stream().forEach(s -> {
                        if (DOMAIN_EXCEPTION_INTERFACE.equals(s.getName())) {
                            isExceptionFromSuperclass.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                    });
                    if (clazz.getPackageName().endsWith(".domain.model.aggregate")) {
                        if (!isAggregate.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + DOMAIN_AGGREGATE_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("DomainAggregate")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以DomainAggregate结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".domain.model.entity")) {
                        if (!isEntity.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + DOMAIN_ENTITY_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("DomainEntity")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以DomainEntity结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".domain.model.valueobject")) {
                        if (!isValueObject.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + DOMAIN_VALUEOBJECT_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("DomainValueObj")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以DomainValueObj结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".domain.model.enums")) {
                        if (!isEnums.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + DOMAIN_ENUMS_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("DomainEnum")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以DomainEnum结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".domain.exception")) {
                        if (!isExceptionFromSuperclass.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + DOMAIN_EXCEPTION_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("DomainException")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以DomainException结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".domain.port")) {
                        if (!isPort.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + DOMAIN_PORT_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("DomainPort")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以DomainPort结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".domain.repository")) {
                        if (!isRepository.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + DOMAIN_REPOSITORY_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("DomainRepository")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以DomainRepository结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".domain.service")) {
                        if (!isService.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + DOMAIN_SERVICE_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("DomainService")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以DomainService结尾"));
                        }
                    }
                }

            }).because("domain 层代码只能按照已有规范限制编写").allowEmptyShould(true);

}
