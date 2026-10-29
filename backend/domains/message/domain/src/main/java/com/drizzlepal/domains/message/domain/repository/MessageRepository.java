package com.drizzlepal.domains.message.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.message.domain.model.aggregate.Message;

/** 站内消息领域仓储端口。 */
public interface MessageRepository extends DomainRepository {

    Message save(Message message);

    Optional<Message> findById(String id);

    List<Message> findByReceiverId(String receiverId, Boolean readStatus, String relatedId, int offset, int limit);

    long countByReceiverId(String receiverId, Boolean readStatus, String relatedId);

    int markReadById(String messageId, String receiverId);

    int markAllReadByReceiverId(String receiverId);

    void deleteById(String id);

}
