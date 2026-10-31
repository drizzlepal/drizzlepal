package com.drizzlepal.domains.content.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.content.application.port.ContentAuthorizationAppPort;
import com.drizzlepal.domains.content.application.service.ContentAppService;
import com.drizzlepal.domains.content.application.service.ContentAppServiceImpl;
import com.drizzlepal.domains.content.domain.port.ContentAuthorPortDomainPort;
import com.drizzlepal.domains.content.domain.port.ContentIndexPortDomainPort;
import com.drizzlepal.domains.content.domain.port.ObjectStoragePortDomainPort;
import com.drizzlepal.domains.content.domain.port.TagQueryPortDomainPort;
import com.drizzlepal.domains.content.domain.port.TextExtractionPortDomainPort;
import com.drizzlepal.domains.content.domain.repository.ContentAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRevisionRepositoryDomainRepository;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepositoryDomainRepository;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

@Configuration
public class ContentAppInfraConfig implements InfrastructureConfig {

    @Bean
    public ContentAppService contentService(ContentRepositoryDomainRepository contentRepository,
            ContentRevisionRepositoryDomainRepository revisionRepository,
            ContentAttachmentRepositoryDomainRepository attachmentRepository,
            ContentShareRepositoryDomainRepository shareRepository, TagQueryPortDomainPort tagQueryPort,
            ObjectStoragePortDomainPort objectStoragePort, ContentIndexPortDomainPort contentIndexPort,
            TextExtractionPortDomainPort textExtractionPort, ContentAuthorizationAppPort authorizationPort,
            ContentAuthorPortDomainPort contentAuthorPort, DomainLogger domainLogger) {
        return new ContentAppServiceImpl(contentRepository, revisionRepository, attachmentRepository, shareRepository,
                tagQueryPort, objectStoragePort, contentIndexPort, textExtractionPort, authorizationPort,
                contentAuthorPort, domainLogger);
    }

}
