package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.auth.application.port.BackupArchiveReaderAppPort;
import com.drizzlepal.domains.auth.application.port.BackupArchiveWriterAppPort;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.service.DataPermissionPolicyAppService;
import com.drizzlepal.domains.auth.application.service.DataPermissionPolicyAppServiceImpl;
import com.drizzlepal.domains.auth.application.service.OrganizationAppService;
import com.drizzlepal.domains.auth.application.service.OrganizationAppServiceImpl;
import com.drizzlepal.domains.auth.application.service.OrganizationTagAppService;
import com.drizzlepal.domains.auth.application.service.PermissionAppService;
import com.drizzlepal.domains.auth.application.service.PermissionAppServiceImpl;
import com.drizzlepal.domains.auth.application.service.ResourceAppService;
import com.drizzlepal.domains.auth.application.service.ResourceAppServiceImpl;
import com.drizzlepal.domains.auth.application.service.RoleAppService;
import com.drizzlepal.domains.auth.application.service.RoleAppServiceImpl;
import com.drizzlepal.domains.auth.application.service.SettingAppService;
import com.drizzlepal.domains.auth.application.service.SettingAppServiceImpl;
import com.drizzlepal.domains.auth.application.service.SystemBackupAppService;
import com.drizzlepal.domains.auth.application.service.SystemBackupAppServiceImpl;
import com.drizzlepal.domains.auth.application.service.UserAppService;
import com.drizzlepal.domains.auth.application.service.UserAppServiceImpl;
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
    public UserAppService userAdminService(UserRepository userRepository, PasswordEncoder passwordEncoder,
            AuthorizationAppService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger) {
        return new UserAppServiceImpl(userRepository, passwordEncoder, authorizationService, permissionCachePort,
                domainLogger);
    }

    @Bean
    public RoleAppService roleAdminService(RoleRepository roleRepository, AuthorizationAppService authorizationService,
            PermissionCachePort permissionCachePort, DomainLogger domainLogger) {
        return new RoleAppServiceImpl(roleRepository, authorizationService, permissionCachePort, domainLogger);
    }

    @Bean
    public PermissionAppService permissionAdminService(PermissionRepository permissionRepository,
            AuthorizationAppService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger) {
        return new PermissionAppServiceImpl(permissionRepository, authorizationService, permissionCachePort,
                domainLogger);
    }

    @Bean
    public ResourceAppService resourceAdminService(ResourceRepository resourceRepository,
            AuthorizationAppService authorizationService, PermissionCachePort permissionCachePort,
            DomainLogger domainLogger, TagQueryPort tagQueryPort) {
        return new ResourceAppServiceImpl(resourceRepository, authorizationService, permissionCachePort, domainLogger,
                tagQueryPort);
    }

    @Bean
    public OrganizationTagAppService organizationTagValidator() {
        return new OrganizationTagAppService();
    }

    @Bean
    public OrganizationAppService organizationAdminService(OrganizationRepository organizationRepository,
            AuthorizationAppService authorizationService, DomainLogger domainLogger, TagQueryPort tagQueryPort,
            OrganizationTagAppService organizationTagValidator) {
        return new OrganizationAppServiceImpl(organizationRepository, authorizationService, domainLogger,
                tagQueryPort, organizationTagValidator);
    }

    @Bean
    public DataPermissionPolicyAppService dataPermissionPolicyAdminService(
            DataPermissionPolicyRepository dataPermissionPolicyRepository, AuthorizationAppService authorizationService,
            PermissionCachePort permissionCachePort, DomainLogger domainLogger) {
        return new DataPermissionPolicyAppServiceImpl(dataPermissionPolicyRepository, authorizationService,
                permissionCachePort, domainLogger);
    }

    @Bean
    public SettingAppService settingAdminService(SettingRepository settingRepository,
            AuthorizationAppService authorizationService, DomainLogger domainLogger) {
        return new SettingAppServiceImpl(settingRepository, authorizationService, domainLogger);
    }

    @Bean
    public SystemBackupAppService systemBackupService(SystemBackupRepository systemBackupRepository,
            BackupDatabasePort backupDatabasePort, BackupStoragePort backupStoragePort,
            BackupObjectStoragePort backupObjectStoragePort, DomainLogger domainLogger,
            BackupArchiveReaderAppPort backupArchiveReader, BackupArchiveWriterAppPort backupArchiveWriter) {
        return new SystemBackupAppServiceImpl(systemBackupRepository, backupDatabasePort, backupStoragePort,
                backupObjectStoragePort, domainLogger, backupArchiveReader, backupArchiveWriter);
    }

}
