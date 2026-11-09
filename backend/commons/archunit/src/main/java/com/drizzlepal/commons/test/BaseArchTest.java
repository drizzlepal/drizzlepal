package com.drizzlepal.commons.test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

@AnalyzeClasses(packages = "com.drizzlepal",
        importOptions = { ImportOption.DoNotIncludeTests.class, OnlyThisModule.class })
public class BaseArchTest {

    /** 禁止使用 record，所有数据承载类应使用 class 替代。 */
    @ArchTest
    static final ArchRule no_record_allowed = classes().that().resideInAPackage("com.drizzlepal..")
            .should(new ArchCondition<>("禁止使用 record，请改用 class") {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    if (clazz.isRecord()) {
                        events.add(
                                SimpleConditionEvent.violated(clazz, "禁止使用 record，请改用 class: " + clazz.getFullName()));
                    }
                }
            }).because("record 是不可变数据载体，不符合本项目可变领域模型与基础设施实现规范，请使用 class 替代").allowEmptyShould(true);

}
