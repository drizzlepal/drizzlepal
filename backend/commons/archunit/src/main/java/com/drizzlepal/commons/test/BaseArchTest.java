package com.drizzlepal.commons.test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import java.util.Optional;
import java.util.Set;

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

    /** 禁止重复声明接口。 */
    @ArchTest
    static final ArchRule no_redundant_superinterfaces = classes()
            .should(new ArchCondition<JavaClass>("not redeclare inherited interfaces") {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    Set<JavaClass> direct = clazz.getRawInterfaces();
                    Optional<JavaClass> superClass = clazz.getRawSuperclass();

                    for (JavaClass i : direct) {
                        // 情况 1：被同一类的其他直接接口继承
                        for (JavaClass j : direct) {
                            if (i != j && j.isAssignableTo(i.getName())) {
                                events.add(SimpleConditionEvent.violated(clazz,
                                        clazz.getName() + " 冗余声明接口 " + i.getName() + "，已被接口 " + j.getName() + " 继承"));
                            }
                        }
                        // 情况 2：父类（链）已经实现了该接口
                        if (superClass.isPresent() && superClass.get().isAssignableTo(i.getName())) {
                            events.add(SimpleConditionEvent.violated(clazz, clazz.getName() + " 冗余声明接口 " + i.getName()
                                    + "，已被父类 " + superClass.get().getName() + " 实现"));
                        }
                    }
                }
            }).allowEmptyShould(true);
}
