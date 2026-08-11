package com.drizzlepal.domains.content.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachment;

public interface ContentAttachmentRepository {

    ContentAttachment save(ContentAttachment attachment);

    Optional<ContentAttachment> findById(String id);

    List<ContentAttachment> findByContentId(String contentId);

    void deleteById(String id);

}
