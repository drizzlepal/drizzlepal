package com.drizzlepal.domains.content.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentShare;

public interface ContentShareRepository {

    ContentShare save(ContentShare share);

    Optional<ContentShare> findByToken(String token);

}
