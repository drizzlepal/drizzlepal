package com.drizzlepal.commons.test.archunit;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

public class ApiPackageRules extends ArchUnitRuleAbstract {

    @ArchTest
    static final ArchRule api_must_not_depend_on_inner_layers = noClasses().that(inLayer("api")).should()
            .dependOnClassesThat(inLayer("domain", "application", "infrastructure", "bootstrap"))
            .because("api 是对外契约，不能暴露领域对象或实现细节").allowEmptyShould(true);

}
