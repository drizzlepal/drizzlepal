package com.drizzlepal.domains.auth.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.auth.application.admin.OrganizationAdminService;
import com.drizzlepal.domains.auth.application.admin.OrganizationAdminServiceImpl;
import com.drizzlepal.domains.auth.application.admin.PermissionAdminService;
import com.drizzlepal.domains.auth.application.admin.PermissionAdminServiceImpl;
import com.drizzlepal.domains.auth.application.admin.ResourceAdminService;
import com.drizzlepal.domains.auth.application.admin.ResourceAdminServiceImpl;
import com.drizzlepal.domains.auth.application.admin.RoleAdminService;
import com.drizzlepal.domains.auth.application.admin.RoleAdminServiceImpl;
import com.drizzlepal.domains.auth.application.admin.UserAdminService;
import com.drizzlepal.domains.auth.application.admin.UserAdminServiceImpl;
import com.drizzlepal.domains.auth.application.query.OrganizationQuery;
import com.drizzlepal.domains.auth.application.query.PermissionQuery;
import com.drizzlepal.domains.auth.application.query.ResourceQuery;
import com.drizzlepal.domains.auth.application.query.RoleQuery;
import com.drizzlepal.domains.auth.application.query.UserQuery;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;
import com.drizzlepal.domains.auth.domain.repository.OrganizationRepository;
import com.drizzlepal.domains.auth.domain.repository.PermissionRepository;
import com.drizzlepal.domains.auth.domain.repository.ResourceRepository;
import com.drizzlepal.domains.auth.domain.repository.RoleRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepository;

@Configuration
public class AdminApplicationConfig {

    @Bean
    public UserAdminService userAdminService(UserRepository userRepository, UserQuery userQuery,
            PasswordEncoder passwordEncoder, DomainLogger domainLogger) {
        return new UserAdminServiceImpl(userRepository, userQuery, passwordEncoder, domainLogger);
    }

    @Bean
    public RoleAdminService roleAdminService(RoleRepository roleRepository, RoleQuery roleQuery,
            DomainLogger domainLogger) {
        return new RoleAdminServiceImpl(roleRepository, roleQuery, domainLogger);
    }

    @Bean
    public PermissionAdminService permissionAdminService(PermissionRepository permissionRepository,
            PermissionQuery permissionQuery, DomainLogger domainLogger) {
        return new PermissionAdminServiceImpl(permissionRepository, permissionQuery, domainLogger);
    }

    @Bean
    public ResourceAdminService resourceAdminService(ResourceRepository resourceRepository, ResourceQuery resourceQuery,
            DomainLogger domainLogger) {
        return new ResourceAdminServiceImpl(resourceRepository, resourceQuery, domainLogger);
    }

    @Bean
    public OrganizationAdminService organizationAdminService(OrganizationRepository organizationRepository,
            OrganizationQuery organizationQuery, DomainLogger domainLogger) {
        return new OrganizationAdminServiceImpl(organizationRepository, organizationQuery, domainLogger);
    }

}
