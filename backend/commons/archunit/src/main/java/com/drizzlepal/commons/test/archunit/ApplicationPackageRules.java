package com.drizzlepal.commons.test.archunit;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

public class ApplicationPackageRules extends ArchUnitRuleAbstract {
    /** 应用层不得依赖 infrastructure/bootstrap 层。 */
    @ArchTest
    static final ArchRule application_must_not_depend_on_infrastructure = noClasses().that(inLayer("application"))
            .should().dependOnClassesThat(inLayer("infrastructure", "bootstrap"))
            .because("application 只依赖接口，实现由 infrastructure 提供").allowEmptyShould(true);

    /** 应用层类须实现基层约束。 */
    @ArchTest
    static final ArchRule api_should_implement_base = classes().that()
            .resideInAPackage("com.drizzlepal.domains..application..").and()
            .resideOutsideOfPackage("com.drizzlepal.domains.common..").should(new ArchCondition<>("application 层类约束") {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    AtomicBoolean isApplicationService = new AtomicBoolean(false);
                    AtomicBoolean isApplicationPort = new AtomicBoolean(false);
                    AtomicBoolean isApplicationExceptionSupperClass = new AtomicBoolean(false);
                    AtomicBoolean isApplicationDto = new AtomicBoolean(false);
                    AtomicBoolean isApplicationAssembler = new AtomicBoolean(false);
                    AtomicBoolean isApplicationModel = new AtomicBoolean(false);
                    AtomicReference<String> matchedType = new AtomicReference<>(null);
                    clazz.getAllRawInterfaces().forEach(i -> {
                        if (i.getName().equals(APPLICATION_SERVICE_INTERFACE)) {
                            isApplicationService.set(true);
                            matchedType.set(APPLICATION_SERVICE_INTERFACE);
                        }
                        if (i.getName().equals(APPLICATION_PORT_INTERFACE)) {
                            isApplicationPort.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(APPLICATION_DTO_INTERFACE)) {
                            isApplicationDto.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(APPLICATION_ASSEMBLER_INTERFACE)) {
                            isApplicationAssembler.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(APPLICATION_MODEL_INTERFACE)) {
                            isApplicationModel.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                    });
                    clazz.getAllRawSuperclasses().forEach(s -> {
                        if (s.getName().equals(APPLICATION_EXCEPTION_INTERFACE)) {
                            isApplicationExceptionSupperClass.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                    });
                    if (clazz.getPackageName().endsWith(".application.service")) {
                        if (!isApplicationService.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + APPLICATION_SERVICE_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("AppService")
                                && !clazz.getFullName().endsWith("AppServiceImpl")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以AppService或者AppServiceImpl结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".application.dto")) {
                        if (!isApplicationDto.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + APPLICATION_DTO_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("AppDto")) {
                            events.add(
                                    SimpleConditionEvent.violated(clazz, "违规类名: " + clazz.getName() + " 不以AppDto结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".application.exception")) {
                        if (!isApplicationExceptionSupperClass.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + APPLICATION_EXCEPTION_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("AppException")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以AppException结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".application.port")) {
                        if (!isApplicationPort.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + APPLICATION_PORT_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("AppPort")) {
                            events.add(
                                    SimpleConditionEvent.violated(clazz, "违规类名: " + clazz.getName() + " 不以AppPort结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".application.model")) {
                        if (!isApplicationModel.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + APPLICATION_MODEL_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("AppModel")) {
                            events.add(
                                    SimpleConditionEvent.violated(clazz, "违规类名: " + clazz.getName() + " 不以AppModel结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".application.assembler")) {
                        if (!isApplicationAssembler.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + APPLICATION_ASSEMBLER_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("AppAssembler")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以AppAssembler结尾"));
                        }
                    }
                }

            }).because("application 层代码只能按照已有规范限制编写").allowEmptyShould(true);

}
