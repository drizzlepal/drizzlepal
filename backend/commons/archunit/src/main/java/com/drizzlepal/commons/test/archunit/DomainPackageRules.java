package com.drizzlepal.commons.test.archunit;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import java.util.List;

import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

public class DomainPackageRules extends ArchUnitRuleAbstract {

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

    @ArchTest
    static final ArchRule domain_must_not_use_forbidden_technology = noClasses().that(inLayer("domain")).should()
            .dependOnClassesThat().resideInAnyPackage(FORBIDDEN_DOMAIN_PACKAGES.toArray(String[]::new))
            .because("领域模型不依赖技术框架，需要外部能力时定义 port/repository 接口").allowEmptyShould(true);

}
