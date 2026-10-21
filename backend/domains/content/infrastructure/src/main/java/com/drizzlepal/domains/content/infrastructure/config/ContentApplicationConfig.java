package com.drizzlepal.domains.content.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.content.application.ContentService;
import com.drizzlepal.domains.content.application.ContentServiceImpl;
import com.drizzlepal.domains.content.application.authorization.ContentAuthorizationPort;
import com.drizzlepal.domains.content.application.query.ContentQuery;
import com.drizzlepal.domains.content.domain.port.ContentAuthorPort;
import com.drizzlepal.domains.content.domain.port.ContentIndexPort;
import com.drizzlepal.domains.content.domain.port.ObjectStoragePort;
import com.drizzlepal.domains.content.domain.port.TagQueryPort;
import com.drizzlepal.domains.content.domain.port.TextExtractionPort;
import com.drizzlepal.domains.content.domain.repository.ContentAttachmentRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRepository;
import com.drizzlepal.domains.content.domain.repository.ContentRevisionRepository;
import com.drizzlepal.domains.content.domain.repository.ContentShareRepository;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

@Configuration
public class ContentApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public ContentService contentService(ContentRepository contentRepository,
            ContentRevisionRepository revisionRepository, ContentAttachmentRepository attachmentRepository,
            ContentShareRepository shareRepository, ContentQuery contentQuery, TagQueryPort tagQueryPort,
            ObjectStoragePort objectStoragePort, ContentIndexPort contentIndexPort,
            TextExtractionPort textExtractionPort, ContentAuthorizationPort authorizationPort,
            ContentAuthorPort contentAuthorPort, DomainLogger domainLogger) {
        return new ContentServiceImpl(contentRepository, revisionRepository, attachmentRepository, shareRepository,
                contentQuery, tagQueryPort, objectStoragePort, contentIndexPort, textExtractionPort,
                authorizationPort, contentAuthorPort, domainLogger);
    }

}
