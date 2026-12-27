package com.drizzlepal.domains.message.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.message.application.service.MessageAppService;
import com.drizzlepal.domains.message.domain.port.CommentAuthorPortDomainPort;
import com.drizzlepal.domains.message.domain.model.aggregate.CommentDomainAggregate;
import com.drizzlepal.domains.message.domain.model.aggregate.MessageDomainAggregate;
import com.drizzlepal.domains.message.domain.repository.CommentLikeDomainRepository;
import com.drizzlepal.domains.message.domain.repository.CommentRepositoryDomainRepository;
import com.drizzlepal.domains.message.domain.repository.MessageRepositoryDomainRepository;
import com.drizzlepal.domains.message.infrastructure.api.MessageInfraApi;
import com.drizzlepal.domains.message.infrastructure.assembler.CommentInfraAssembler;
import com.drizzlepal.domains.message.infrastructure.assembler.MessageInfraAssembler;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.CommentInfraDataObj;
import com.drizzlepal.domains.message.infrastructure.persistence.dataobject.MessageInfraDataObj;

/**
 * 消息域基础设施配置/门面/装配器测试，覆盖零散未覆盖类。
 */
class MessageInfraConfigTest {

    @Test
    void messageService_shouldCreateApplicationService() {
        MessageRepositoryDomainRepository messageRepository = mock(MessageRepositoryDomainRepository.class);
        CommentRepositoryDomainRepository commentRepository = mock(CommentRepositoryDomainRepository.class);
        CommentLikeDomainRepository commentLikeRepository = mock(CommentLikeDomainRepository.class);
        CommentAuthorPortDomainPort commentAuthorPort = mock(CommentAuthorPortDomainPort.class);

        TestIo.input("config", "MessageAppInfraConfig");
        MessageAppService service = new MessageAppInfraConfig().messageService(messageRepository, commentRepository,
                commentLikeRepository, commentAuthorPort);

        TestIo.output("servicePresent", service != null);
        assertNotNull(service);
    }

    @Test
    void mybatisPlusInfraConfig_shouldInstantiate() {
        TestIo.input("config", "MybatisPlusInfraConfig");

        MybatisPlusInfraConfig config = new MybatisPlusInfraConfig();

        TestIo.output("configPresent", config != null);
        assertNotNull(config);
    }

    @Test
    void messageInfraApi_shouldInstantiate() {
        TestIo.input("api", "MessageInfraApi");

        MessageInfraApi api = new MessageInfraApi();

        TestIo.output("apiPresent", api != null);
        assertNotNull(api);
    }

    @Test
    void assemblers_nullDataObject_shouldReturnNull() {
        TestIo.input("messageDataObject", "null");
        assertNull(MessageInfraAssembler.toDomain(null));

        TestIo.input("commentDataObject", "null");
        assertNull(CommentInfraAssembler.toDomain(null));

        TestIo.output("bothNull", true);
    }

    @Test
    void messageAssembler_shouldRoundTrip() {
        MessageDomainAggregate message = new MessageDomainAggregate("msg-1", "user-1", "user-2", "hello", "SYSTEM");

        TestIo.input("messageId", "msg-1");
        MessageInfraDataObj dataObject = MessageInfraAssembler.toDataObject(message);
        MessageDomainAggregate restored = MessageInfraAssembler.toDomain(dataObject);

        TestIo.output("content", restored.getContent());
        assertEquals("msg-1", dataObject.getId());
        assertEquals("hello", restored.getContent());
    }

    @Test
    void commentAssembler_shouldRoundTrip() {
        CommentDomainAggregate comment = new CommentDomainAggregate("cmt-1", "POST", "target-1", "user-1", null,
                "great");

        TestIo.input("commentId", "cmt-1");
        CommentInfraDataObj dataObject = CommentInfraAssembler.toDataObject(comment);
        CommentDomainAggregate restored = CommentInfraAssembler.toDomain(dataObject);

        TestIo.output("content", restored.getContent());
        assertEquals("cmt-1", dataObject.getId());
        assertEquals("great", restored.getContent());
    }
}
