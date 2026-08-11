package com.drizzlepal.domains.content.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.content.domain.model.aggregate.Content;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;

public interface ContentRepository {

    Content save(Content content);

    Optional<Content> findById(ContentId id);

    void deleteById(ContentId id);

}
