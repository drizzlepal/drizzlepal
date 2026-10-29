package com.drizzlepal.domains.resume.application.service;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.dto.CreateKnowledgeCommand;
import com.drizzlepal.domains.resume.application.dto.KnowledgeResult;
import com.drizzlepal.domains.resume.application.dto.UpdateKnowledgeCommand;

/** 知识条目应用服务。 */
public interface KnowledgeService extends ApplicationService {

    KnowledgeResult create(CreateKnowledgeCommand command, String ownerId);

    KnowledgeResult update(UpdateKnowledgeCommand command, String ownerId);

    void delete(String id, String ownerId);

    List<KnowledgeResult> list(String keyword, String skillId, String ownerId);

}
