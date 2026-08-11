package com.drizzlepal.domains.content.domain.repository;

import java.util.List;

import com.drizzlepal.domains.content.domain.model.valueobject.ContentRevision;

public interface ContentRevisionRepository {

    int nextRevNo(String contentId);

    void append(ContentRevision revision);

    List<ContentRevision> findByContentId(String contentId);

    ContentRevision findByIdAndRevNo(String contentId, int revNo);

}
