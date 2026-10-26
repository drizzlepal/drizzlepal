package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.auth.application.admin.DataPermissionPolicyAdminService;
import com.drizzlepal.domains.auth.application.admin.DataPermissionPolicyAdminServiceImpl;
import com.drizzlepal.domains.auth.application.admin.OrganizationAdminService;
import com.drizzlepal.domains.auth.application.admin.OrganizationAdminServiceImpl;
import com.drizzlepal.domains.auth.application.admin.PermissionAdminService;
import com.drizzlepal.domains.auth.application.admin.PermissionAdminServiceImpl;
import com.drizzlepal.domains.auth.application.admin.ResourceAdminService;
import com.drizzlepal.domains.auth.application.admin.ResourceAdminServiceImpl;
import com.drizzlepal.domains.auth.application.admin.RoleAdminService;
import com.drizzlepal.domains.auth.application.admin.RoleAdminServiceImpl;
import com.drizzlepal.domains.auth.application.admin.SettingAdminService;
import com.drizzlepal.domains.auth.application.admin.SettingAdminServiceImpl;
import com.drizzlepal.domains.auth.application.admin.UserAdminService;
import com.drizzlepal.domains.auth.application.admin.UserAdminServiceImpl;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.service.OrganizationTagValidator;
import com.drizzlepal.domains.auth.application.service.SystemBackupService;
import com.drizzlepal.domains.auth.application.service.SystemBackupServiceImpl;
import com.drizzlepal.domains.auth.application.query.DataPermissionPolicyQuery;
import com.drizzlepal.domains.auth.application.query.OrganizationQuery;
import com.drizzlepal.domains.auth.application.query.PermissionQuery;
import com.drizzlepal.domains.auth.application.query.ResourceQuery;
import com.drizzlepal.domains.auth.application.query.RoleQuery;
import com.drizzlepal.domains.auth.application.query.UserQuery;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.port.BackupDatabasePort;
import com.drizzlepal.domains.auth.domain.port.BackupObjectStoragePort;
import com.drizzlepal.domains.auth.domain.port.BackupStoragePort;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePort;
import com.drizzlepal.domains.auth.domain.port.TagQueryPort;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepository;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepository;
import com.drizzlepal.domains.auth.domain.repository.PermissionRepository;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepository;
import com.drizzlepal.domains.auth.domain.repository.RoleRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingRepository;
import com.drizzlepal.domains.auth.domain.repository.SystemBackupRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;

@Configuration
public class AdminApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public UserAdminService userAdminService(UserRepository userRepository, UserQuery userQuery,
            PasswordEncoder passwordEncoder, AuthorizationService authorizationService,
            PermissionCachePort permissionCachePort, DomainLogger domainLogger) {
        return new UserAdminServiceImpl(userRepository, userQuery, passwordEncoder, authorizationService,
                permissionCachePort, domainLogger);
    }

    @Bean
    public RoleAdminService roleAdminService(RoleRepository roleRepository, RoleQuery roleQuery,
            AuthorizationService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger) {
        return new RoleAdminServiceImpl(roleRepository, roleQuery, authorizationService, permissionCachePort,
                domainLogger);
    }

    @Bean
    public PermissionAdminService permissionAdminService(PermissionRepository permissionRepository,
            PermissionQuery permissionQuery, AuthorizationService authorizationService,
            PermissionCachePort permissionCachePort, DomainLogger domainLogger) {
        return new PermissionAdminServiceImpl(permissionRepository, permissionQuery, authorizationService,
                permissionCachePort, domainLogger);
    }

    @Bean
    public ResourceAdminService resourceAdminService(ResourceRepository resourceRepository, ResourceQuery resourceQuery,
            AuthorizationService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger, TagQueryPort tagQueryPort) {
        return new ResourceAdminServiceImpl(resourceRepository, resourceQuery, authorizationService,
                permissionCachePort, domainLogger, tagQueryPort);
    }

    @Bean
    public OrganizationTagValidator organizationTagValidator() {
        return new OrganizationTagValidator();
    }

    @Bean
    public OrganizationAdminService organizationAdminService(OrganizationRepository organizationRepository,
            OrganizationQuery organizationQuery, AuthorizationService authorizationService, DomainLogger domainLogger,
            TagQueryPort tagQueryPort, OrganizationTagValidator organizationTagValidator) {
        return new OrganizationAdminServiceImpl(organizationRepository, organizationQuery, authorizationService,
                domainLogger, tagQueryPort, organizationTagValidator);
    }

    @Bean
    public DataPermissionPolicyAdminService dataPermissionPolicyAdminService(
            DataPermissionPolicyRepository dataPermissionPolicyRepository,
            DataPermissionPolicyQuery dataPermissionPolicyQuery, AuthorizationService authorizationService,
            PermissionCachePort permissionCachePort, DomainLogger domainLogger) {
        return new DataPermissionPolicyAdminServiceImpl(dataPermissionPolicyRepository, dataPermissionPolicyQuery,
                authorizationService, permissionCachePort, domainLogger);
    }

    @Bean
    public SettingAdminService settingAdminService(SettingRepository settingRepository,
            AuthorizationService authorizationService, DomainLogger domainLogger) {
        return new SettingAdminServiceImpl(settingRepository, authorizationService, domainLogger);
    }

    @Bean
    public SystemBackupService systemBackupService(SystemBackupRepository systemBackupRepository,
            BackupDatabasePort backupDatabasePort, BackupStoragePort backupStoragePort,
            BackupObjectStoragePort backupObjectStoragePort, DomainLogger domainLogger) {
        return new SystemBackupServiceImpl(systemBackupRepository, backupDatabasePort, backupStoragePort,
                backupObjectStoragePort, domainLogger);
    }

}
