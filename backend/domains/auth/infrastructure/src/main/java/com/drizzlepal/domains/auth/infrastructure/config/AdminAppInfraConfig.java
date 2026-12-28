package com.drizzlepal.domains.auth.infrastructure.config;

import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.auth.application.port.BackupArchiveReaderAppPort;
import com.drizzlepal.domains.auth.application.port.BackupArchiveWriterAppPort;
import com.drizzlepal.domains.auth.infrastructure.port.BackupArchiveReaderImplInfraPort;
import com.drizzlepal.domains.auth.infrastructure.port.BackupArchiveWriterImplInfraPort;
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
import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;
import com.drizzlepal.domains.auth.domain.port.BackupDatabasePortDomainPort;
import com.drizzlepal.domains.auth.domain.port.BackupObjectStoragePortDomainPort;
import com.drizzlepal.domains.auth.domain.port.BackupStoragePortDomainPort;
import com.drizzlepal.domains.auth.domain.port.PermissionCachePortDomainPort;
import com.drizzlepal.domains.auth.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.auth.domain.repository.DataPermissionPolicyRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.PermissionRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.RoleRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SettingRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.SystemBackupRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort;

@Configuration
public class AdminAppInfraConfig implements InfrastructureConfig {

    @Bean
    public UserAppService userAdminService(UserRepositoryDomainRepository userRepository,
            PasswordEncoderDomainPort passwordEncoder, AuthorizationAppService authorizationService,
            BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard,
            PermissionCachePortDomainPort permissionCachePort, DomainLogger domainLogger) {
        return new UserAppServiceImpl(userRepository, passwordEncoder, authorizationService,
                builtInEntityDeleteGuard, permissionCachePort, domainLogger);
    }

    @Bean
    public RoleAppService roleAdminService(RoleRepositoryDomainRepository roleRepository,
            AuthorizationAppService authorizationService,
            BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard,
            PermissionCachePortDomainPort permissionCachePort, DomainLogger domainLogger) {
        return new RoleAppServiceImpl(roleRepository, authorizationService, builtInEntityDeleteGuard,
                permissionCachePort, domainLogger);
    }

    @Bean
    public PermissionAppService permissionAdminService(PermissionRepositoryDomainRepository permissionRepository,
            AuthorizationAppService authorizationService,
            BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard,
            PermissionCachePortDomainPort permissionCachePort, DomainLogger domainLogger) {
        return new PermissionAppServiceImpl(permissionRepository, authorizationService, builtInEntityDeleteGuard,
                permissionCachePort, domainLogger);
    }

    @Bean
    public ResourceAppService resourceAdminService(ResourceRepositoryDomainRepository resourceRepository,
            AuthorizationAppService authorizationService,
            BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuard,
            PermissionCachePortDomainPort permissionCachePort, DomainLogger domainLogger,
            TagQueryPortDomainPort tagQueryPort) {
        return new ResourceAppServiceImpl(resourceRepository, authorizationService, builtInEntityDeleteGuard,
                permissionCachePort, domainLogger, tagQueryPort);
    }

    @Bean
    public OrganizationTagAppService organizationTagValidator() {
        return new OrganizationTagAppService();
    }

    @Bean
    public OrganizationAppService organizationAdminService(
            OrganizationRepositoryDomainRepository organizationRepository, AuthorizationAppService authorizationService,
            DomainLogger domainLogger, TagQueryPortDomainPort tagQueryPort,
            OrganizationTagAppService organizationTagValidator) {
        return new OrganizationAppServiceImpl(organizationRepository, authorizationService, domainLogger, tagQueryPort,
                organizationTagValidator);
    }

    @Bean
    public DataPermissionPolicyAppService dataPermissionPolicyAdminService(
            DataPermissionPolicyRepositoryDomainRepository dataPermissionPolicyRepository,
            AuthorizationAppService authorizationService, PermissionCachePortDomainPort permissionCachePort,
            DomainLogger domainLogger) {
        return new DataPermissionPolicyAppServiceImpl(dataPermissionPolicyRepository, authorizationService,
                permissionCachePort, domainLogger);
    }

    @Bean
    public SettingAppService settingAdminService(SettingRepositoryDomainRepository settingRepository,
            AuthorizationAppService authorizationService, DomainLogger domainLogger) {
        return new SettingAppServiceImpl(settingRepository, authorizationService, domainLogger);
    }

    @Bean
    public SystemBackupAppService systemBackupService(SystemBackupRepositoryDomainRepository systemBackupRepository,
            BackupDatabasePortDomainPort backupDatabasePort, BackupStoragePortDomainPort backupStoragePort,
            BackupObjectStoragePortDomainPort backupObjectStoragePort, DomainLogger domainLogger,
            BackupArchiveReaderAppPort backupArchiveReader, BackupArchiveWriterAppPort backupArchiveWriter) {
        return new SystemBackupAppServiceImpl(systemBackupRepository, backupDatabasePort, backupStoragePort,
                backupObjectStoragePort, domainLogger, backupArchiveReader, backupArchiveWriter);
    }

    /**
     * 备份 zip 解析器。
     *
     * @return 备份存档读取端口
     */
    @Bean
    public BackupArchiveReaderAppPort backupArchiveReader() {
        return new BackupArchiveReaderImplInfraPort();
    }

    /**
     * 备份 zip 写出器。
     *
     * @return 备份存档写出端口
     */
    @Bean
    public BackupArchiveWriterAppPort backupArchiveWriter() {
        return new BackupArchiveWriterImplInfraPort();
    }

}
