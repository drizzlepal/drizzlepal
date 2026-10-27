package com.drizzlepal.commons.test.archunit;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import java.util.Set;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;

public class InfrastructurePackageRules extends ArchUnitRuleAbstract {
    static DescribedPredicate<JavaClass> inRelativePath(String... paths) {
        return DescribedPredicate.describe("位于包 " + Set.of(paths), c -> {
            Location loc = locate(c.getPackageName());
            if (loc == null) {
                return false;
            }
            for (String p : paths) {
                if (loc.path().equals(p) || loc.path().startsWith(p + ".")) {
                    return true;
                }
            }
            return false;
        });
    }

    @ArchTest
    static final ArchRule infrastructure_must_not_depend_on_bootstrap = noClasses().that(inLayer("infrastructure"))
            .should().dependOnClassesThat(inLayer("bootstrap")).because("bootstrap 只负责装配，不被任何层依赖")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule ports_and_repositories_implemented_in_infrastructure = classes().that().areNotInterfaces()
            .and().implement(inRelativePath("domain.repository", "domain.port", "application.port"))
            .should(ArchCondition.from(inLayer("infrastructure"))).because("接口在内层，实现在 infrastructure（依赖反转）")
            .allowEmptyShould(true);
}
