package com.drizzlepal.domains.content.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.content.application.port.ContentAuthorizationAppPort;
import com.drizzlepal.domains.content.application.service.ContentAppService;
import com.drizzlepal.domains.content.application.service.ContentAppServiceImpl;
import com.drizzlepal.domains.content.domain.port.ContentAuthorPort;
import com.drizzlepal.domains.content.domain.port.ContentIndexPort;
import com.drizzlepal.domains.content.domain.port.ObjectStoragePort;
import com.drizzlepal.domains.content.domain.port.TagQueryPort;
import com.drizzlepal.domains.content.domain.port.TextExtractionPort;
import com.drizzlepal.domains.content.domain.repository.ContentAttachmentRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRevisionRepository;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepository;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

@Configuration
public class ContentApplicationConfig implements InfrastructureConfig {

    @Bean
    public ContentAppService contentService(ContentRepository contentRepository,
            ContentRevisionRepository revisionRepository, ContentAttachmentRepository attachmentRepository,
            ContentShareRepository shareRepository, TagQueryPort tagQueryPort, ObjectStoragePort objectStoragePort,
            ContentIndexPort contentIndexPort, TextExtractionPort textExtractionPort,
            ContentAuthorizationAppPort authorizationPort, ContentAuthorPort contentAuthorPort,
            DomainLogger domainLogger) {
        return new ContentAppServiceImpl(contentRepository, revisionRepository, attachmentRepository, shareRepository,
                tagQueryPort, objectStoragePort, contentIndexPort, textExtractionPort, authorizationPort,
                contentAuthorPort, domainLogger);
    }

}
