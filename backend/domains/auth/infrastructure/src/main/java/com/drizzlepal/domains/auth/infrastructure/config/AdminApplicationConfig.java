package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.auth.application.port.BackupArchiveReader;
import com.drizzlepal.domains.auth.application.port.BackupArchiveWriter;
import com.drizzlepal.domains.auth.application.service.AuthorizationService;
import com.drizzlepal.domains.auth.application.service.DataPermissionPolicyAdminService;
import com.drizzlepal.domains.auth.application.service.DataPermissionPolicyAdminServiceImpl;
import com.drizzlepal.domains.auth.application.service.OrganizationAdminService;
import com.drizzlepal.domains.auth.application.service.OrganizationAdminServiceImpl;
import com.drizzlepal.domains.auth.application.service.OrganizationTagValidator;
import com.drizzlepal.domains.auth.application.service.PermissionAdminService;
import com.drizzlepal.domains.auth.application.service.PermissionAdminServiceImpl;
import com.drizzlepal.domains.auth.application.service.ResourceAdminService;
import com.drizzlepal.domains.auth.application.service.ResourceAdminServiceImpl;
import com.drizzlepal.domains.auth.application.service.RoleAdminService;
import com.drizzlepal.domains.auth.application.service.RoleAdminServiceImpl;
import com.drizzlepal.domains.auth.application.service.SettingAdminService;
import com.drizzlepal.domains.auth.application.service.SettingAdminServiceImpl;
import com.drizzlepal.domains.auth.application.service.SystemBackupService;
import com.drizzlepal.domains.auth.application.service.SystemBackupServiceImpl;
import com.drizzlepal.domains.auth.application.service.UserAdminService;
import com.drizzlepal.domains.auth.application.service.UserAdminServiceImpl;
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
public class AdminApplicationConfig implements InfrastructureConfig {

    @Bean
    public UserAdminService userAdminService(UserRepository userRepository, PasswordEncoder passwordEncoder,
            AuthorizationService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger) {
        return new UserAdminServiceImpl(userRepository, passwordEncoder, authorizationService, permissionCachePort,
                domainLogger);
    }

    @Bean
    public RoleAdminService roleAdminService(RoleRepository roleRepository, AuthorizationService authorizationService,
            PermissionCachePort permissionCachePort, DomainLogger domainLogger) {
        return new RoleAdminServiceImpl(roleRepository, authorizationService, permissionCachePort, domainLogger);
    }

    @Bean
    public PermissionAdminService permissionAdminService(PermissionRepository permissionRepository,
            AuthorizationService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger) {
        return new PermissionAdminServiceImpl(permissionRepository, authorizationService, permissionCachePort,
                domainLogger);
    }

    @Bean
    public ResourceAdminService resourceAdminService(ResourceRepository resourceRepository,
            AuthorizationService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger, TagQueryPort tagQueryPort) {
        return new ResourceAdminServiceImpl(resourceRepository, authorizationService, permissionCachePort, domainLogger,
                tagQueryPort);
    }

    @Bean
    public OrganizationTagValidator organizationTagValidator() {
        return new OrganizationTagValidator();
    }

    @Bean
    public OrganizationAdminService organizationAdminService(OrganizationRepository organizationRepository,
            AuthorizationService authorizationService, DomainLogger domainLogger, TagQueryPort tagQueryPort,
            OrganizationTagValidator organizationTagValidator) {
        return new OrganizationAdminServiceImpl(organizationRepository, authorizationService, domainLogger,
                tagQueryPort, organizationTagValidator);
    }

    @Bean
    public DataPermissionPolicyAdminService dataPermissionPolicyAdminService(
            DataPermissionPolicyRepository dataPermissionPolicyRepository, AuthorizationService authorizationService,
            PermissionCachePort permissionCachePort, DomainLogger domainLogger) {
        return new DataPermissionPolicyAdminServiceImpl(dataPermissionPolicyRepository, authorizationService,
                permissionCachePort, domainLogger);
    }

    @Bean
    public SettingAdminService settingAdminService(SettingRepository settingRepository,
            AuthorizationService authorizationService, DomainLogger domainLogger) {
        return new SettingAdminServiceImpl(settingRepository, authorizationService, domainLogger);
    }

    @Bean
    public SystemBackupService systemBackupService(SystemBackupRepository systemBackupRepository,
            BackupDatabasePort backupDatabasePort, BackupStoragePort backupStoragePort,
            BackupObjectStoragePort backupObjectStoragePort, DomainLogger domainLogger,
            BackupArchiveReader backupArchiveReader, BackupArchiveWriter backupArchiveWriter) {
        return new SystemBackupServiceImpl(systemBackupRepository, backupDatabasePort, backupStoragePort,
                backupObjectStoragePort, domainLogger, backupArchiveReader, backupArchiveWriter);
    }

}
