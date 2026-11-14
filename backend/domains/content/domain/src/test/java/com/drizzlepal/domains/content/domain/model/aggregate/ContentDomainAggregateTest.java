package com.drizzlepal.domains.content.domain.model.aggregate;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.model.aggregate.DomainAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKindDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatusDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;

class ContentDomainAggregateTest implements DomainAggregate {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 12, 0);

    @Test
    void shouldApplyDefaultsWhenStatusAndVisibilityAreNull() {
        ContentDomainAggregate content = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-1"), "u1", ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                null, null, null);
        TestIo.input("id", "c-1");
        TestIo.output("status", content.getStatus().name());
        TestIo.output("visibility", content.getVisibility().name());
        TestIo.output("heatScore", content.getHeatScore());
        assertEquals("u1", content.getOwnerId());
        assertEquals(ContentTypeDomainEnum.NOTE, content.getType());
        assertEquals("标题", content.getTitle());
        assertEquals("MARKDOWN", content.getBodyFormat());
        assertEquals("正文", content.getBody());
        assertEquals(ContentStatusDomainEnum.DRAFT, content.getStatus());
        assertEquals(VisibilityDomainEnum.PRIVATE, content.getVisibility());
        assertEquals(0, content.getHeatScore());
        assertTrue(content.getTagIds().isEmpty());
    }

    @Test
    void shouldNormalizeBodyFormatByType() {
        // 不支持正文的类型 → bodyFormat 恒为 null，body 恒为 null
        ContentDomainAggregate multimedia = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-2"), "u1", ContentTypeDomainEnum.MULTIMEDIA, "标题", "摘要", "MARKDOWN",
                "正文", ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PUBLIC, null);
        TestIo.input("type", "MULTIMEDIA");
        TestIo.output("bodyFormat", multimedia.getBodyFormat());
        TestIo.output("body", multimedia.getBody());
        assertNull(multimedia.getBodyFormat());
        assertNull(multimedia.getBody());

        // 支持正文且体积格式为空白 → 取类型默认 MARKDOWN
        ContentDomainAggregate note = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-3"), "u1", ContentTypeDomainEnum.NOTE, "标题", "摘要", "   ", "正文",
                ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE, null);
        TestIo.input("bodyFormat", "   ");
        TestIo.output("normalized", note.getBodyFormat());
        assertEquals("MARKDOWN", note.getBodyFormat());
        assertEquals("正文", note.getBody());
    }

    @Test
    void shouldRejectBlankOwnerIdAndTitleAndNullType() {
        TestIo.input("ownerId", "   ");
        TestIo.output("exception", IllegalArgumentException.class.getSimpleName());
        assertThrows(IllegalArgumentException.class,
                () -> new ContentDomainAggregate(new ContentIdDomainValueObj("c-1"), "   ", ContentTypeDomainEnum.NOTE,
                        "标题", "摘要", "MARKDOWN", "正文", null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ContentDomainAggregate(new ContentIdDomainValueObj("c-1"), "u1", ContentTypeDomainEnum.NOTE,
                        "   ", "摘要", "MARKDOWN", "正文", null, null, null));
        assertThrows(IllegalArgumentException.class,
                () -> new ContentDomainAggregate(new ContentIdDomainValueObj("c-1"), "u1", null, "标题", "摘要", "MARKDOWN",
                        "正文", null, null, null));
    }

    @Test
    void shouldPublishAndUnpublish() {
        ContentDomainAggregate content = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-1"), "u1", ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE, null);
        content.publish();
        TestIo.output("status", content.getStatus().name());
        assertEquals(ContentStatusDomainEnum.PUBLISHED, content.getStatus());
        content.unpublish();
        assertEquals(ContentStatusDomainEnum.DRAFT, content.getStatus());
    }

    @Test
    void shouldArchiveAndUnarchive() {
        ContentDomainArchiveStates();
    }

    @Test
    void shouldThrowOnIllegalStatusTransition() {
        ContentDomainAggregate published = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-1"), "u1", ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                ContentStatusDomainEnum.PUBLISHED, VisibilityDomainEnum.PRIVATE, null);
        TestIo.input("transition", "PUBLISHED->publish");
        TestIo.output("exception", IllegalStateTransitionException.class.getSimpleName());
        assertThrows(IllegalStateTransitionException.class, published::publish);
        // 已发布可归档，不抛；归档后不可取消发布，抛
        published.archive();
        assertEquals(ContentStatusDomainEnum.ARCHIVED, published.getStatus());
        assertThrows(IllegalStateTransitionException.class, published::unpublish);
        ContentDomainAggregate archived = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-2"), "u1", ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                ContentStatusDomainEnum.ARCHIVED, VisibilityDomainEnum.PRIVATE, null);
        assertThrows(IllegalStateTransitionException.class, archived::publish);
        assertThrows(IllegalStateTransitionException.class, archived::unpublish);
    }

    @Test
    void shouldSetBodyFormatAndReNormalize() {
        ContentDomainAggregate content = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-1"), "u1", ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE, null);
        content.setBodyFormat("HTML");
        TestIo.output("bodyFormat", content.getBodyFormat());
        assertEquals("HTML", content.getBodyFormat());
        // 多媒体类型设置 bodyFormat 也恒为 null
        ContentDomainAggregate multimedia = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-2"), "u1", ContentTypeDomainEnum.MULTIMEDIA, "标题", "摘要", null, null,
                ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE, null);
        multimedia.setBodyFormat("MARKDOWN");
        assertNull(multimedia.getBodyFormat());
    }

    @Test
    void shouldUpdateMutableFields() {
        ContentDomainAggregate content = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-1"), "u1", ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE, null);
        content.setTitle("新标题");
        content.setSummary("新摘要");
        content.setBody("新正文");
        content.setVisibility(VisibilityDomainEnum.PUBLIC);
        content.setCoverObjectKey("cover/1.jpg");
        TestIo.input("title", "新标题");
        TestIo.output("visibility", content.getVisibility().name());
        assertEquals("新标题", content.getTitle());
        assertEquals("新摘要", content.getSummary());
        assertEquals("新正文", content.getBody());
        assertEquals(VisibilityDomainEnum.PUBLIC, content.getVisibility());
        assertEquals("cover/1.jpg", content.getCoverObjectKey());
    }

    @Test
    void shouldIncrementHeatScoreFromNull() {
        ContentDomainAggregate content = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-1"), "u1", ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE, null);
        content.incrementHeatScore();
        TestIo.output("heatScore", content.getHeatScore());
        assertEquals(1, content.getHeatScore());
        content.incrementHeatScore();
        assertEquals(2, content.getHeatScore());
    }

    @Test
    void shouldSetTagIdsAndNormalize() {
        ContentDomainAggregate content = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-1"), "u1", ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE, null);
        content.setTagIds(null);
        assertTrue(content.getTagIds().isEmpty());
        content.setTagIds(List.of("t1", "t1", "t2"));
        TestIo.input("tagIds", 3);
        TestIo.output("normalized", content.getTagIds());
        assertEquals(List.of("t1", "t2"), content.getTagIds());
    }

    // helper: archive/unarchive paths
    private void ContentDomainArchiveStates() {
        ContentDomainAggregate draft = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-1"), "u1", ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                ContentStatusDomainEnum.DRAFT, VisibilityDomainEnum.PRIVATE, null);
        draft.archive();
        assertEquals(ContentStatusDomainEnum.ARCHIVED, draft.getStatus());
        draft.unarchive();
        assertEquals(ContentStatusDomainEnum.DRAFT, draft.getStatus());

        ContentDomainAggregate published = new ContentDomainAggregate(
                new ContentIdDomainValueObj("c-2"), "u1", ContentTypeDomainEnum.NOTE, "标题", "摘要", "MARKDOWN", "正文",
                ContentStatusDomainEnum.PUBLISHED, VisibilityDomainEnum.PRIVATE, null);
        published.archive();
        assertEquals(ContentStatusDomainEnum.ARCHIVED, published.getStatus());
    }

}
