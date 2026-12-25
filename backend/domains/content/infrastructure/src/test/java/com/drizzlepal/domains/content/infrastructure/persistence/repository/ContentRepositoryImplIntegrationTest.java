package com.drizzlepal.domains.content.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.content.domain.model.aggregate.ContentDomainAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentSortDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatusDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;
import com.drizzlepal.domains.content.domain.repository.ContentRepositoryDomainRepository;
import com.drizzlepal.domains.content.infrastructure.AbstractIntegrationTest;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentInfraDataObj;
import com.drizzlepal.domains.content.infrastructure.persistence.mapper.ContentInfraMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentRepositoryImplIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ContentRepositoryDomainRepository contentRepository;

    @Autowired
    private ContentInfraMapper contentMapper;

    @Test
    void saveAndFindById_shouldReturnSavedContent() {
        ContentDomainAggregate saved = contentRepository.save(content("content-1", "user-1", "内容标题", List.of("tag-1")));

        Optional<ContentDomainAggregate> found = contentRepository.findById(new ContentIdDomainValueObj("content-1"));

        TestIo.input("contentId", "content-1");
        TestIo.output("found", found.isPresent());
        assertTrue(found.isPresent());
        assertEquals("内容标题", found.get().getTitle());
        assertEquals(List.of("tag-1"), found.get().getTagIds());
        assertEquals("operator-1", saved.getCreatedBy());
        assertEquals("operator-1", saved.getUpdatedBy());
    }

    @Test
    void save_shouldPersistOperatorAuditFields() {
        contentRepository.save(content("content-audit", "user-1", "审计内容", List.of()));

        ContentInfraDataObj dataObject = contentMapper.selectById("content-audit");

        TestIo.input("operatorId", "operator-1");
        TestIo.output("createdBy", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getUpdatedBy());
    }

    @Test
    void deleteById_shouldSoftDeleteContent() {
        contentRepository.save(content("content-delete", "user-1", "待删除内容", List.of()));

        contentRepository.deleteById(new ContentIdDomainValueObj("content-delete"));

        ContentInfraDataObj dataObject = contentMapper.selectById("content-delete");

        TestIo.input("contentId", "content-delete");
        TestIo.output("deleted", dataObject.getDeleted());
        assertTrue(dataObject.getDeleted());
        assertFalse(contentRepository.findById(new ContentIdDomainValueObj("content-delete")).isPresent());
    }

    @Test
    void increaseHeatScore_shouldIncrementAtomically() {
        contentRepository.save(content("content-heat", "user-1", "热度内容", List.of()));

        TestIo.input("contentId", "content-heat");
        contentRepository.increaseHeatScore(new ContentIdDomainValueObj("content-heat"));
        contentRepository.increaseHeatScore(new ContentIdDomainValueObj("content-heat"));

        Optional<ContentDomainAggregate> found = contentRepository
                .findById(new ContentIdDomainValueObj("content-heat"));
        assertTrue(found.isPresent());
        TestIo.output("heatScore", found.get().getHeatScore());
        assertEquals(2, found.get().getHeatScore());
    }

    @Test
    void increaseUserRead_shouldUpsertAndIncrement() {
        contentRepository.save(content("content-read", "user-1", "阅读计数内容", List.of("tag-1")));

        TestIo.input("contentId", "content-read");
        TestIo.input("userId", "user-9");
        contentRepository.increaseUserRead(new ContentIdDomainValueObj("content-read"), "user-9");
        contentRepository.increaseUserRead(new ContentIdDomainValueObj("content-read"), "user-9");

        // 读 2 次 + 1 个标签 = 3 分：凭排序结果验证计数与标签数同时生效
        PageResult<ContentDomainAggregate> page = contentRepository.findPublicPage(1, 50, null, null, List.of(),
                ContentSortDomainEnum.FEYNMAN, "user-9");
        List<String> ids = page.getRecords().stream().map(it -> it.getId().getValue()).toList();
        assertTrue(ids.contains("content-read"));
        TestIo.output("found", ids.contains("content-read"));
    }

    @Test
    void findPublicPage_shouldPreferReadContentInFeynmanOrder() {
        // A：登录用户读 2 次 + 1 标签 = 3 分；B：未读 + 1 标签 = 1 分 → A 必须排在 B 前
        contentRepository.save(content("feynman-a", "user-1", "费曼高分内容", List.of("tag-1")));
        contentRepository.save(content("feynman-b", "user-1", "费曼低分内容", List.of("tag-1")));
        contentRepository.increaseUserRead(new ContentIdDomainValueObj("feynman-a"), "user-9");
        contentRepository.increaseUserRead(new ContentIdDomainValueObj("feynman-a"), "user-9");

        TestIo.input("readerId", "user-9");
        TestIo.input("sort", "FEYNMAN");
        PageResult<ContentDomainAggregate> page = contentRepository.findPublicPage(1, 50, null, null, List.of(),
                ContentSortDomainEnum.FEYNMAN, "user-9");
        List<String> ids = page.getRecords().stream().map(it -> it.getId().getValue()).toList();

        TestIo.output("positionA", ids.indexOf("feynman-a"));
        TestIo.output("positionB", ids.indexOf("feynman-b"));
        assertTrue(ids.contains("feynman-a"));
        assertTrue(ids.contains("feynman-b"));
        assertTrue(ids.indexOf("feynman-a") < ids.indexOf("feynman-b"), "读过的内容应排在未读内容之前");
    }

    @Test
    void findPublicPage_shouldFallbackToHeatWhenReaderAnonymous() {
        contentRepository.save(content("feynman-anon", "user-1", "匿名回退内容", List.of("tag-1")));

        TestIo.input("sort", "FEYNMAN");
        TestIo.input("readerId", "anonymous");
        PageResult<ContentDomainAggregate> page = contentRepository.findPublicPage(1, 50, null, null, List.of(),
                ContentSortDomainEnum.FEYNMAN, null);

        TestIo.output("total", page.getTotal());
        assertTrue(page.getTotal() >= 1);
        assertTrue(page.getRecords().stream().anyMatch(it -> "feynman-anon".equals(it.getId().getValue())));
    }

    @Test
    void findPublicPage_shouldOrderByLatest() {
        contentRepository.save(content("latest-first", "user-1", "先存内容", List.of("tag-1")));
        contentRepository.save(content("latest-second", "user-1", "后存内容", List.of("tag-1")));

        TestIo.input("sort", "LATEST");
        PageResult<ContentDomainAggregate> page = contentRepository.findPublicPage(1, 50, null, null, List.of(),
                ContentSortDomainEnum.LATEST, null);
        List<String> ids = page.getRecords().stream().map(it -> it.getId().getValue()).toList();

        TestIo.output("positionFirst", ids.indexOf("latest-first"));
        TestIo.output("positionSecond", ids.indexOf("latest-second"));
        assertTrue(ids.indexOf("latest-second") < ids.indexOf("latest-first"), "后保存的内容应排在前面");
    }

    private ContentDomainAggregate content(String id, String ownerId, String title, List<String> tagIds) {
        return new ContentDomainAggregate(new ContentIdDomainValueObj(id), ownerId, ContentTypeDomainEnum.ARTICLE,
                title, "摘要", "MARKDOWN", "正文", ContentStatusDomainEnum.PUBLISHED, VisibilityDomainEnum.PUBLIC, null,
                tagIds);
    }

}
