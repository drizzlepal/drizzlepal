package com.drizzlepal.domains.message.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;

/** 站内消息领域仓储端口。 */
public interface MessageRepositoryDomainRepository extends DomainRepository {

    /** 保存消息。 */
    MessageDomainAggregate save(MessageDomainAggregate message);

    /** 按 ID 查找消息。 */
    Optional<MessageDomainAggregate> findById(String id);

    /** 按接收方 ID、阅读状态、关联业务 ID 分页查找消息列表。 */
    List<MessageDomainAggregate> findByReceiverId(String receiverId, Boolean readStatus, String relatedId, int offset,
            int limit);

    /** 统计接收方消息总数。 */
    long countByReceiverId(String receiverId, Boolean readStatus, String relatedId);

    /** 统计接收方未读消息总数。 */
    long countUnreadByReceiverId(String receiverId);

    /** 按 ID 和接收方标记消息已读。 */
    int markReadById(String messageId, String receiverId);

    /** 按接收方标记所有消息已读。 */
    int markAllReadByReceiverId(String receiverId);

    /** 按 ID 删除消息。 */
    void deleteById(String id);

}
