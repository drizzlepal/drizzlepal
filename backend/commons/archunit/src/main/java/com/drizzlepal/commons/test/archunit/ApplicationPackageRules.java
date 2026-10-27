package com.drizzlepal.commons.test.archunit;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

public class ApplicationPackageRules extends ArchUnitRuleAbstract {
    @ArchTest
    static final ArchRule application_must_not_depend_on_infrastructure = noClasses().that(inLayer("application"))
            .should().dependOnClassesThat(inLayer("infrastructure", "bootstrap"))
            .because("application 只依赖接口，实现由 infrastructure 提供").allowEmptyShould(true);

}
