package com.drizzlepal.commons.test;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;

@AnalyzeClasses(packages = "com.drizzlepal.domains",
        importOptions = { ImportOption.DoNotIncludeTests.class, OnlyThisModule.class })
public class ArchitectureTest {

    @ArchTest
    static final ArchTests ddd = ArchTests.in(DomainDriverDesignRules.class);

}