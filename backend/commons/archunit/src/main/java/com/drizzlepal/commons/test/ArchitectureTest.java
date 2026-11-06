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

    /** DDD 分层包规则：api/application/domain/infrastructure 包边界与依赖方向。 */
    @ArchTest
    static final ArchTests dddPackageRules = ArchTests.in(PackageRules.class);

    /** API 包规则：command/result  POJO 与 Serializable 接口。 */
    @ArchTest
    static final ArchTests dddApiPackageRules = ArchTests.in(ApiPackageRules.class);

    /** Domain 包规则：值对象/聚合/端口与领域服务约定。 */
    @ArchTest
    static final ArchTests dddDomainPackageRules = ArchTests.in(DomainPackageRules.class);

    /** Application 包规则：AppService/Dto/模型与应用异常约定。 */
    @ArchTest
    static final ArchTests dddApplicationPackageRules = ArchTests.in(ApplicationPackageRules.class);

    /** Infrastructure 包规则：DO/仓储/配置与禁止 record 约定。 */
    @ArchTest
    static final ArchTests dddInfrastructurePackageRules = ArchTests.in(InfrastructurePackageRules.class);

}