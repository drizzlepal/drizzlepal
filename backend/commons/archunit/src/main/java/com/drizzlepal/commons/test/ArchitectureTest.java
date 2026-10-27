package com.drizzlepal.commons.test;

import com.drizzlepal.commons.test.archunit.ApiPackageRules;
import com.drizzlepal.commons.test.archunit.ApplicationPackageRules;
import com.drizzlepal.commons.test.archunit.DomainPackageRules;
import com.drizzlepal.commons.test.archunit.InfrastructurePackageRules;
import com.drizzlepal.commons.test.archunit.PackageRules;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.junit.ArchTests;

@AnalyzeClasses(packages = "com.drizzlepal.domains",
        importOptions = { ImportOption.DoNotIncludeTests.class, OnlyThisModule.class })
public class ArchitectureTest {

    @ArchTest
    static final ArchTests dddPackageRules = ArchTests.in(PackageRules.class);

    @ArchTest
    static final ArchTests dddApiPackageRules = ArchTests.in(ApiPackageRules.class);

    @ArchTest
    static final ArchTests dddDomainPackageRules = ArchTests.in(DomainPackageRules.class);

    @ArchTest
    static final ArchTests dddApplicationPackageRules = ArchTests.in(ApplicationPackageRules.class);

    @ArchTest
    static final ArchTests dddInfrastructurePackageRules = ArchTests.in(InfrastructurePackageRules.class);

}