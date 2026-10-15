package com.drizzlepal.domains.resume.application;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.resume.application.command.CreateKnowledgeCommand;
import com.drizzlepal.domains.resume.application.command.UpdateKnowledgeCommand;
import com.drizzlepal.domains.resume.application.result.KnowledgeResult;

/** 知识条目应用服务。 */
public interface KnowledgeService extends ApplicationService {

    KnowledgeResult create(CreateKnowledgeCommand command, String ownerId);

    KnowledgeResult update(UpdateKnowledgeCommand command, String ownerId);

    void delete(String id, String ownerId);

    List<KnowledgeResult> list(String keyword, String skillId, String ownerId);

}
