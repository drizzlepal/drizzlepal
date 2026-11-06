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

public class ApiPackageRules extends ArchUnitRuleAbstract {

    /** API 层不得依赖内层（domain/application/infrastructure/bootstrap）。 */
    @ArchTest
    static final ArchRule api_must_not_depend_on_inner_layers = noClasses().that(inLayer("api")).should()
            .dependOnClassesThat(inLayer("domain", "application", "infrastructure", "bootstrap"))
            .because("api 是对外契约，不能暴露领域对象或实现细节").allowEmptyShould(true);

    /** API 层类须实现基层约束（arch interfaces / 契约）。 */
    @ArchTest
    static final ArchRule api_should_implement_base = classes().that().resideInAPackage("com.drizzlepal.domains..api..")
            .and().resideOutsideOfPackage("com.drizzlepal.domains.common..").and()
            .resideOutsideOfPackage("com.drizzlepal.domains..infrastructure.api")
            .should(new ArchCondition<>("api 层类约束") {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    AtomicBoolean isRpcApi = new AtomicBoolean(false);
                    AtomicBoolean isRpcApiCommand = new AtomicBoolean(false);
                    AtomicBoolean isRpcApiResult = new AtomicBoolean(false);
                    AtomicReference<String> matchedType = new AtomicReference<>(null);
                    clazz.getAllRawInterfaces().stream().forEach(i -> {
                        if (i.getName().equals(API_INTERFACE)) {
                            isRpcApi.set(true);
                            matchedType.set(API_INTERFACE);
                        }
                        if (i.getName().equals(API_COMMAND_INTERFACE)) {
                            isRpcApiCommand.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                        if (i.getName().equals(API_RESULT_INTERFACE)) {
                            isRpcApiResult.set(true);
                            checkMatched(clazz, events, matchedType);
                        }
                    });
                    if (clazz.getPackageName().endsWith(".api")) {
                        if (!clazz.isInterface()) {
                            events.add(SimpleConditionEvent.violated(clazz, "违规类: " + clazz.getName() + " 不是接口"));
                            return;
                        }
                        if (!isRpcApi.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + API_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("RpcApi")) {
                            events.add(
                                    SimpleConditionEvent.violated(clazz, "违规类名: " + clazz.getName() + " 不以RpcApi结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".api.result")) {
                        if (!isRpcApiResult.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + API_RESULT_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("RpcApiResult")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以RpcApiResult结尾"));
                        }
                    }
                    if (clazz.getPackageName().endsWith(".api.command")) {
                        if (!isRpcApiCommand.get()) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类: " + clazz.getName() + " 未继承 " + API_COMMAND_INTERFACE));
                        } else if (!clazz.getFullName().endsWith("RpcApiCommand")) {
                            events.add(SimpleConditionEvent.violated(clazz,
                                    "违规类名: " + clazz.getName() + " 不以RpcApiCommand结尾"));
                        }
                    }
                }

            }).because("所有内部对外接口层都必须实现接口 com.drizzlepal.domains.common.api.RpcApi; 并且这个包里面只能是接口")
            .allowEmptyShould(true);

}
