package com.drizzlepal.commons.test.archunit;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

public class InfrastructurePackageRules extends ArchUnitRuleAbstract {
    /**
     * 构建包相对路径匹配断言：判断类所在的包是否等于或位于给定路径下。
     *
     * @param paths 包相对路径（如 domain.model.aggregate）
     * @return 匹配断言
     */
    static DescribedPredicate<JavaClass> inRelativePath(String... paths) {
        return DescribedPredicate.describe("位于包 " + Set.of(paths), c -> {
            Location loc = locate(c.getPackageName());
            if (loc == null) {
                return false;
            }
            for (String p : paths) {
                if (loc.getPath().equals(p) || loc.getPath().startsWith(p + ".")) {
                    return true;
                }
            }
            return false;
        });
    }

    /** 基础设施层不得依赖 bootstrap 层。 */
    @ArchTest
    static final ArchRule infrastructure_must_not_depend_on_bootstrap = noClasses().that(inLayer("infrastructure"))
            .should().dependOnClassesThat(inLayer("bootstrap")).because("bootstrap 只负责装配，不被任何层依赖")
            .allowEmptyShould(true);

    /** 仓储与端口接口的实现类须放在 infrastructure 层。 */
    @ArchTest
    static final ArchRule ports_and_repositories_implemented_in_infrastructure = classes().that().areNotInterfaces()
            .and().implement(inRelativePath("domain.repository", "domain.port", "application.port"))
            .should(ArchCondition.from(inLayer("infrastructure"))).because("接口在内层，实现在 infrastructure（依赖反转）")
            .allowEmptyShould(true);

    /** infrastructure 层代码只能按照已有规范限制编写。 */
    @ArchTest
    static final ArchRule infrastructure_should_implement_base = classes().that()
            .resideInAPackage("com.drizzlepal.domains..infrastructure..").and()
            .resideOutsideOfPackage("com.drizzlepal.domains.common..")
            .should(new ArchCondition<>("infrastructure 层类约束") {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    AtomicBoolean isApi = new AtomicBoolean(false);
                    AtomicBoolean isAssembler = new AtomicBoolean(false);
                    AtomicBoolean isConfig = new AtomicBoolean(false);
                    AtomicBoolean isController = new AtomicBoolean(false);
                    AtomicBoolean isControllerRequest = new AtomicBoolean(false);
                    AtomicBoolean isControllerResponse = new AtomicBoolean(false);
                    AtomicBoolean isExceptionClass = new AtomicBoolean(false);
                    AtomicBoolean isPersistenceDataobject = new AtomicBoolean(false);
                    AtomicBoolean isPersistenceMapper = new AtomicBoolean(false);
                    AtomicBoolean isPersistenceRepository = new AtomicBoolean(false);
                    AtomicBoolean isPersistencePort = new AtomicBoolean(false);
                    AtomicReference<String> matchedType = new AtomicReference<>(null);
                    clazz.getAllRawInterfaces().stream().forEach(i -> {
                        if (i.getName().equals(INFRASTRUCTURE_API)) {
                            isApi.set(true);
                            matchedType.set(INFRASTRUCTURE_API);
                        }
                        if (i.getName().equals(INFRASTRUCTURE_ASSEMBLER)) {
                            isAssembler.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(INFRASTRUCTURE_CONFIG)) {
                            isConfig.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(INFRASTRUCTURE_CONTROLLER)) {
                            isController.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(INFRASTRUCTURE_CONTROLLER_REQUEST)) {
                            isControllerRequest.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(INFRASTRUCTURE_CONTROLLER_RESPONSE)) {
                            isControllerResponse.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(INFRASTRUCTURE_PERSISTENCE_DATAOBJECT)) {
                            isPersistenceDataobject.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(INFRASTRUCTURE_PERSISTENCE_MAPPER)) {
                            isPersistenceMapper.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(INFRASTRUCTURE_PERSISTENCE_REPOSITORY)) {
                            isPersistenceRepository.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(INFRASTRUCTURE_PERSISTENCE_PORT)) {
                            isPersistencePort.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                    });
                    clazz.getAllRawInterfaces().stream().forEach(i -> {
                        if (i.getName().equals(INFRASTRUCTURE_EXCEPTION_CLASS)) {
                            isExceptionClass.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                    });
                    if (clazz.getPackageName().endsWith(".api")) {
                        if (!isApi.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + INFRASTRUCTURE_API));
                        } else if (!clazz.getFullName().endsWith("InfraApi")) {
                            events.add(
                                    SimpleConditionEvent.violated(clazz, "违规类名: " + clazz.getName() + " 不以InfraApi结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".assembler")) {
                        if (!isAssembler.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + INFRASTRUCTURE_ASSEMBLER));
                        } else if (!clazz.getFullName().endsWith("InfraAssembler")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以InfraAssembler结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".config")) {
                        if (!isConfig.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + INFRASTRUCTURE_CONFIG));
                        } else if (!clazz.getFullName().endsWith("InfraConfig")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以InfraConfig结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".controller")) {
                        if (!isController.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + INFRASTRUCTURE_CONTROLLER));
                        } else if (!clazz.getFullName().endsWith("InfraController")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以InfraController结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".request")) {
                        if (!isControllerRequest.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + INFRASTRUCTURE_CONTROLLER_REQUEST));
                        } else if (!clazz.getFullName().endsWith("InfraRequest")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以InfraRequest结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".result")) {
                        if (!isControllerResponse.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + INFRASTRUCTURE_CONTROLLER_RESPONSE));
                        } else if (!clazz.getFullName().endsWith("InfraResult")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以InfraResult结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".dataobject")) {
                        if (!isPersistenceDataobject.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + INFRASTRUCTURE_PERSISTENCE_DATAOBJECT));
                        } else if (!clazz.getFullName().endsWith("InfraDataObj")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以InfraDataObj结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".mapper")) {
                        if (!isPersistenceMapper.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + INFRASTRUCTURE_PERSISTENCE_MAPPER));
                        } else if (!clazz.getFullName().endsWith("InfraMapper")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以InfraMapper结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".repository")) {
                        if (!isPersistenceRepository.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + INFRASTRUCTURE_PERSISTENCE_REPOSITORY));
                        } else if (!clazz.getFullName().endsWith("InfraRepository")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以InfraRepository结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".port")) {
                        if (!isPersistencePort.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + INFRASTRUCTURE_PERSISTENCE_PORT));
                        } else if (!clazz.getFullName().endsWith("InfraPort")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以InfraPort结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".exception")) {
                        if (!isExceptionClass.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + INFRASTRUCTURE_EXCEPTION_CLASS));
                        } else if (!clazz.getFullName().endsWith("InfraException")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以InfraException结尾"));
                        }
                    }
                }

            }).because("infrastructure 层代码只能按照已有规范限制编写").allowEmptyShould(true);

    /** 所有 controller 接口方法必须有 @TraceLog 注解。 */
    @ArchTest
    static final ArchRule controller_must_have_auditlog = classes().that().haveNameMatching(".*Controller")
            .should(new ArchCondition<>("所有 controller 接口方法必须有 @TraceLog 注解") {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    clazz.getMethods().stream().forEach(method -> {
                        boolean hasHttpMapping = method.getAnnotations().stream()
                                .anyMatch(a -> a.getRawType().getName().contains("Mapping"));

                        if (hasHttpMapping) {
                            boolean hasTraceLog = method.getAnnotations().stream().anyMatch(a -> a.getRawType()
                                    .getName().equals("com.drizzlepal.commons.logging.annotation.TraceLog"));

                            if (!hasTraceLog) {
                                events.add(SimpleConditionEvent.violated(method, "controller 接口方法缺少 @TraceLog 注解: "
                                        + clazz.getSimpleName() + "." + method.getName()));
                            }
                        }
                    });
                }
            }).because("所有 controller 接口必须标注 @TraceLog 以便操作审计日志记录").allowEmptyShould(true);

    /** 所有 api 接口实现方法必须有 @TraceLog 注解。 */
    @ArchTest
    static final ArchRule api_must_have_auditlog = classes().that().haveNameMatching(".*Api")
            .should(new ArchCondition<>("所有 api 接口实现方法必须有 @TraceLog 注解") {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    String infraApiClassName = "com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi";
                    if (!clazz.isAssignableTo(infraApiClassName)) {
                        return;
                    }
                    clazz.getMethods().stream()
                            .filter(method -> method.getModifiers().contains(JavaModifier.PUBLIC))
                            .filter(method -> !method.getModifiers().contains(JavaModifier.STATIC))
                            .filter(method -> !method.getName().equals("<init>"))
                            .forEach(method -> {
                                boolean hasTraceLog = method.getAnnotations().stream()
                                        .anyMatch(a -> a.getRawType()
                                                .getName().equals("com.drizzlepal.commons.logging.annotation.TraceLog"));

                                if (!hasTraceLog) {
                                    events.add(SimpleConditionEvent.violated(method,
                                            "api 接口方法缺少 @TraceLog 注解: "
                                                    + clazz.getSimpleName() + "." + method.getName()));
                                }
                            });
                }
            }).because("所有 api 接口必须标注 @TraceLog 以便操作审计日志记录").allowEmptyShould(true);

    /** Dubbo 消费端降级 Mock 必须实现 {@link ArchUnitRuleAbstract#INFRASTRUCTURE_MOCK} 标记接口。 */
    @ArchTest
    static final ArchRule dubbo_mock_must_implement_mock_interface = classes().that()
            .resideInAPackage("com.drizzlepal.domains..infrastructure.dubbo.mock..")
            .should(new ArchCondition<>("Dubbo 消费端降级 Mock 必须实现 " + INFRASTRUCTURE_MOCK) {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    boolean implemented = clazz.getInterfaces().stream()
                            .anyMatch(i -> INFRASTRUCTURE_MOCK.equals(i.getName()))
                            || clazz.getAllRawSuperclasses().stream()
                                    .anyMatch(s -> INFRASTRUCTURE_MOCK.equals(s.getName()));
                    if (!implemented) {
                        events.add(SimpleConditionEvent.violated(clazz,
                                "未实现 " + INFRASTRUCTURE_MOCK + ": " + clazz.getFullName()));
                    }
                }
            }).because("Dubbo 消费端降级 Mock 必须标记 RpcApiMock，才能被 Dubbo 反射实例化并走降级路径")
            .allowEmptyShould(true);

    /** Dubbo 消费端降级 Mock 类名必须以 Mock 结尾。 */
    @ArchTest
    static final ArchRule dubbo_mock_class_name_must_end_with_mock = classes().that()
            .resideInAPackage("com.drizzlepal.domains..infrastructure.dubbo.mock..")
            .should(new ArchCondition<>("Dubbo 消费端降级 Mock 类名以 Mock 结尾") {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    if (!clazz.getSimpleName().endsWith("Mock")) {
                        events.add(SimpleConditionEvent.violated(clazz,
                                "类名不以 Mock 结尾: " + clazz.getFullName()));
                    }
                }
            }).allowEmptyShould(true);

    /** 禁止使用 record，所有数据承载类应使用 class 替代。 */
    @ArchTest
    static final ArchRule no_record_allowed = classes().that()
            .resideInAPackage("com.drizzlepal.domains..")
            .should(new ArchCondition<>("禁止使用 record，请改用 class") {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    if (clazz.isRecord()) {
                        events.add(SimpleConditionEvent.violated(clazz,
                                "禁止使用 record，请改用 class: " + clazz.getFullName()));
                    }
                }
            }).because("record 是不可变数据载体，不符合本项目可变领域模型与基础设施实现规范，请使用 class 替代")
            .allowEmptyShould(true);

}
