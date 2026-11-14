package com.drizzlepal.domains.common.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseDO;

/**
 * {@link BaseMybatisPlusRepository} 单测：用 Mockito mock Mapper 验证 upsert
 * 分支、软删除与审计钩子触发。
 */
class BaseMybatisPlusRepositoryDomainRepositoryTest {

    private static class TestEntityDO extends BaseAuditDO {

        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

    }

    private static class TestEntityRepository
            extends
                BaseMybatisPlusRepository<BaseMapper<TestEntityDO>, TestEntityDO> {

        private final List<String> hooks = new ArrayList<>();

        protected TestEntityRepository(BaseMapper<TestEntityDO> mapper) {
            super(mapper);
        }

        public List<String> getHooks() {
            return hooks;
        }

        @Override
        protected void beforeCreate(TestEntityDO current, LocalDateTime now) {
            hooks.add("beforeCreate");
            current.setUpdatedBy("tester");
        }

        @Override
        protected void beforeUpdate(TestEntityDO existed, TestEntityDO current, LocalDateTime now) {
            hooks.add("beforeUpdate");
            current.setUpdatedBy("tester");
        }

    }

    @SuppressWarnings("unchecked")
    private BaseMapper<TestEntityDO> mockMapper() {
        return (BaseMapper<TestEntityDO>) Mockito.mock(BaseMapper.class);
    }

    @Test
    void saveOrUpdateInsertsWhenNotFound() {
        TestIo.input("scenario", "id 不存在时走 insert 分支");

        BaseMapper<TestEntityDO> mapper = mockMapper();
        Mockito.when(mapper.selectById("id-1")).thenReturn(null);
        TestEntityRepository repository = new TestEntityRepository(mapper);

        TestEntityDO dataObject = new TestEntityDO();
        dataObject.setId("id-1");
        dataObject.setName("created");
        repository.saveOrUpdate(dataObject);

        ArgumentCaptor<TestEntityDO> captor = ArgumentCaptor.forClass(TestEntityDO.class);
        Mockito.verify(mapper).insert(captor.capture());
        TestEntityDO inserted = captor.getValue();
        Mockito.verify(mapper, Mockito.never()).updateById(Mockito.any(TestEntityDO.class));

        TestIo.output("insert",
                "deleted=" + inserted.getDeleted() + ",createdAt=" + (inserted.getCreatedAt() != null) + ",updatedAt="
                        + (inserted.getUpdatedAt() != null) + ",updatedBy=" + inserted.getUpdatedBy() + ",hooks="
                        + repository.getHooks());
        org.junit.jupiter.api.Assertions.assertEquals(Boolean.FALSE, inserted.getDeleted());
        org.junit.jupiter.api.Assertions.assertNotNull(inserted.getCreatedAt());
        org.junit.jupiter.api.Assertions.assertNotNull(inserted.getUpdatedAt());
        org.junit.jupiter.api.Assertions.assertEquals("tester", inserted.getUpdatedBy());
        org.junit.jupiter.api.Assertions.assertEquals(List.of("beforeCreate"), repository.getHooks());
    }

    @Test
    void saveOrUpdateUpdatesWhenExists() {
        TestIo.input("scenario", "id 已存在时走 update 分支");

        BaseMapper<TestEntityDO> mapper = mockMapper();
        LocalDateTime oldCreatedAt = LocalDateTime.of(2026, 1, 1, 0, 0);
        TestEntityDO existed = new TestEntityDO();
        existed.setId("id-1");
        existed.setDeleted(Boolean.FALSE);
        existed.setCreatedAt(oldCreatedAt);
        existed.setUpdatedAt(oldCreatedAt);
        Mockito.when(mapper.selectById("id-1")).thenReturn(existed);
        TestEntityRepository repository = new TestEntityRepository(mapper);

        TestEntityDO dataObject = new TestEntityDO();
        dataObject.setId("id-1");
        dataObject.setName("updated");
        repository.saveOrUpdate(dataObject);

        ArgumentCaptor<TestEntityDO> captor = ArgumentCaptor.forClass(TestEntityDO.class);
        Mockito.verify(mapper).updateById(captor.capture());
        TestEntityDO updated = captor.getValue();
        Mockito.verify(mapper, Mockito.never()).insert(Mockito.any(TestEntityDO.class));

        TestIo.output("update",
                "createdAtPreserved=" + oldCreatedAt.equals(updated.getCreatedAt()) + ",deletedPreserved="
                        + (updated.getDeleted() != null) + ",updatedBy=" + updated.getUpdatedBy() + ",hooks="
                        + repository.getHooks());
        org.junit.jupiter.api.Assertions.assertEquals(oldCreatedAt, updated.getCreatedAt());
        org.junit.jupiter.api.Assertions.assertEquals(Boolean.FALSE, updated.getDeleted());
        org.junit.jupiter.api.Assertions.assertNotNull(updated.getUpdatedAt());
        org.junit.jupiter.api.Assertions.assertEquals("tester", updated.getUpdatedBy());
        org.junit.jupiter.api.Assertions.assertEquals(List.of("beforeUpdate"), repository.getHooks());
    }

    @Test
    void findActiveByIdFiltersSoftDeletedAndMissing() {
        TestIo.input("scenario", "软删除或不存在均返回 empty");

        BaseMapper<TestEntityDO> mapper = mockMapper();
        TestEntityDO softDeleted = new TestEntityDO();
        softDeleted.setId("id-del");
        softDeleted.setDeleted(Boolean.TRUE);
        Mockito.when(mapper.selectById("id-del")).thenReturn(softDeleted);
        Mockito.when(mapper.selectById("id-missing")).thenReturn(null);
        TestEntityRepository repository = new TestEntityRepository(mapper);

        Optional<TestEntityDO> deletedResult = repository.findActiveById("id-del");
        Optional<TestEntityDO> missingResult = repository.findActiveById("id-missing");

        TestIo.output("filtered",
                "deletedEmpty=" + deletedResult.isEmpty() + ",missingEmpty=" + missingResult.isEmpty());
        org.junit.jupiter.api.Assertions.assertTrue(deletedResult.isEmpty());
        org.junit.jupiter.api.Assertions.assertTrue(missingResult.isEmpty());
    }

    @Test
    void findActiveByIdReturnsActiveRecord() {
        TestIo.input("scenario", "未软删除记录返回 Optional.of");

        BaseMapper<TestEntityDO> mapper = mockMapper();
        TestEntityDO active = new TestEntityDO();
        active.setId("id-active");
        active.setDeleted(Boolean.FALSE);
        Mockito.when(mapper.selectById("id-active")).thenReturn(active);
        TestEntityRepository repository = new TestEntityRepository(mapper);

        Optional<TestEntityDO> result = repository.findActiveById("id-active");

        TestIo.output("active",
                "present=" + result.isPresent() + ",id=" + result.map(BaseDO::getId).orElseGet(() -> "none"));
        org.junit.jupiter.api.Assertions.assertTrue(result.isPresent());
        org.junit.jupiter.api.Assertions.assertEquals("id-active", result.get().getId());
    }

    @Test
    void softDeleteByIdMarksDeletedAndRefreshesUpdatedAt() {
        TestIo.input("scenario", "软删除仅置 deleted=true 并刷新 updatedAt");

        BaseMapper<TestEntityDO> mapper = mockMapper();
        TestEntityRepository repository = new TestEntityRepository(mapper);

        TestEntityDO dataObject = new TestEntityDO();
        dataObject.setId("id-del");
        repository.softDeleteById(dataObject);

        ArgumentCaptor<TestEntityDO> captor = ArgumentCaptor.forClass(TestEntityDO.class);
        Mockito.verify(mapper).updateById(captor.capture());
        TestEntityDO updated = captor.getValue();

        TestIo.output("softDelete",
                "deleted=" + updated.getDeleted() + ",updatedAt=" + (updated.getUpdatedAt() != null));
        org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE, updated.getDeleted());
        org.junit.jupiter.api.Assertions.assertNotNull(updated.getUpdatedAt());
    }

}
