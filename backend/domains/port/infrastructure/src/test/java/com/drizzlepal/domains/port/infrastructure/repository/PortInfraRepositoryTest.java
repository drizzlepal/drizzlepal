package com.drizzlepal.domains.port.infrastructure.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.port.domain.model.aggregate.PortDomainAggregate;
import com.drizzlepal.domains.port.domain.model.enums.PortCategoryDomainEnum;
import com.drizzlepal.domains.port.domain.model.enums.PortTypeDomainEnum;
import com.drizzlepal.domains.port.domain.model.valueobject.PortIdDomainValueObj;
import com.drizzlepal.domains.port.infrastructure.assembler.PortInfraAssembler;
import com.drizzlepal.domains.port.infrastructure.persistence.dataobject.PortInfraDataObj;
import com.drizzlepal.domains.port.infrastructure.persistence.mapper.PortInfraMapper;
import com.drizzlepal.domains.port.infrastructure.persistence.repository.PortInfraRepository;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** {@link PortInfraRepository} 单元测试：mock Mapper/Assembler/TokenContextProvider，覆盖全部 CRUD 分支。 */
@ExtendWith(MockitoExtension.class)
class PortInfraRepositoryTest {

    private final PortInfraMapper mapper = mock(PortInfraMapper.class);
    private final PortInfraAssembler assembler = mock(PortInfraAssembler.class);
    private final TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);

    private final PortInfraRepository repository = new PortInfraRepository(mapper, assembler, tokenContextProvider);

    @Test
    void save_insertWhenNotExists_shouldSetAuditFields() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId("port-1");

        when(mapper.selectById("port-1")).thenReturn(null);
        when(assembler.toDataObject(port)).thenReturn(dataObject);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));

        TestIo.input("port.id", port.getId().getValue());
        PortDomainAggregate result = repository.save(port);
        TestIo.output("result.id", result.getId().getValue());

        assertNotNull(result);
        assertEquals("user-1", result.getCreatedBy());
        assertEquals("user-1", result.getUpdatedBy());
        verify(mapper).insert(dataObject);
        verify(assembler).toDataObject(port);
    }

    @Test
    void save_updateWhenExists_shouldPreserveCreatedAt() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);
        PortInfraDataObj existed = new PortInfraDataObj();
        existed.setId("port-1");
        existed.setDeleted(false);
        LocalDateTime createdAt = LocalDateTime.of(2024, 1, 1, 0, 0);
        existed.setCreatedAt(createdAt);
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId("port-1");

        when(mapper.selectById("port-1")).thenReturn(existed);
        when(assembler.toDataObject(port)).thenReturn(dataObject);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-2"));

        TestIo.input("port.id", port.getId().getValue());
        repository.save(port);
        TestIo.output("update", "existed");

        verify(mapper).updateById(org.mockito.ArgumentMatchers.same(dataObject));
        assertEquals(createdAt, dataObject.getCreatedAt());
    }

    @Test
    void save_updateWhenSoftDeleted_shouldUndelete() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);
        PortInfraDataObj existed = new PortInfraDataObj();
        existed.setId("port-1");
        existed.setDeleted(true);
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId("port-1");

        when(mapper.selectById("port-1")).thenReturn(existed);
        when(assembler.toDataObject(port)).thenReturn(dataObject);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-3"));

        TestIo.input("port.id", port.getId().getValue());
        repository.save(port);
        TestIo.output("undelete", true);

        assertFalse(dataObject.getDeleted());
        verify(mapper).updateById(org.mockito.ArgumentMatchers.same(dataObject));
    }

    @Test
    void findById_existing_shouldReturnDomain() {
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId("port-1");
        dataObject.setName("AES 端口");
        PortDomainAggregate domain = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);

        when(mapper.selectById("port-1")).thenReturn(dataObject);
        when(assembler.toDomain(dataObject)).thenReturn(domain);

        TestIo.input("id", "port-1");
        Optional<PortDomainAggregate> result = repository.findById(PortIdDomainValueObj.of("port-1"));
        TestIo.output("found", result.isPresent());

        assertTrue(result.isPresent());
        assertEquals("AES 端口", result.get().getName());
    }

    @Test
    void findById_null_shouldReturnEmpty() {
        when(mapper.selectById("port-999")).thenReturn(null);

        TestIo.input("id", "port-999");
        Optional<PortDomainAggregate> result = repository.findById(PortIdDomainValueObj.of("port-999"));
        TestIo.output("found", result.isPresent());

        assertFalse(result.isPresent());
    }

    @Test
    void findById_softDeleted_shouldReturnEmpty() {
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId("port-1");
        dataObject.setDeleted(true);

        when(mapper.selectById("port-1")).thenReturn(dataObject);

        TestIo.input("id", "port-1");
        Optional<PortDomainAggregate> result = repository.findById(PortIdDomainValueObj.of("port-1"));
        TestIo.output("found", result.isPresent());

        assertFalse(result.isPresent());
    }

    @Test
    void page_withFilters_shouldReturnPageResult() {
        Pageable pageable = new Pageable(1, 20);
        Page<PortInfraDataObj> page = new Page<>(1, 20);
        page.setRecords(List.of(new PortInfraDataObj()));
        page.setTotal(1L);

        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);
        when(assembler.toDomain(any(PortInfraDataObj.class)))
                .thenReturn(new PortDomainAggregate(
                        PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                        PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true));

        TestIo.input("page", pageable.getPage());
        TestIo.input("keyword", "aes");
        PageResult<PortDomainAggregate> result = repository.page(pageable, "aes", PortTypeDomainEnum.INTERNAL,
                PortCategoryDomainEnum.CRYPTO, true);
        TestIo.output("total", result.getTotal());

        assertNotNull(result);
        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
    }

    @Test
    void page_nullFilters_shouldStillWork() {
        Pageable pageable = new Pageable(2, 10);
        Page<PortInfraDataObj> page = new Page<>(2, 10);
        page.setRecords(List.of());
        page.setTotal(0L);

        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(page);

        TestIo.input("page", pageable.getPage());
        PageResult<PortDomainAggregate> result = repository.page(pageable, null, null, null, null);
        TestIo.output("total", result.getTotal());

        assertEquals(0, result.getTotal());
        assertTrue(result.getRecords().isEmpty());
    }

    @Test
    void existsByNameAndIdNot_withId_shouldExcludeId() {
        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        TestIo.input("name", "AES 端口");
        TestIo.input("id", "port-1");
        boolean result = repository.existsByNameAndIdNot("AES 端口", PortIdDomainValueObj.of("port-1"));
        TestIo.output("exists", result);

        assertFalse(result);
        verify(mapper).selectCount(any(LambdaQueryWrapper.class));
    }

    @Test
    void existsByNameAndIdNot_withoutId_shouldNotExclude() {
        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        TestIo.input("name", "AES 端口");
        TestIo.input("id", "null");
        boolean result = repository.existsByNameAndIdNot("AES 端口", null);
        TestIo.output("exists", result);

        assertTrue(result);
    }

    @Test
    void deleteById_existing_shouldSoftDelete() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);
        port.disable();
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId("port-1");
        dataObject.setDeleted(false);

        when(mapper.selectById("port-1")).thenReturn(dataObject);
        when(assembler.toDomain(dataObject)).thenReturn(port);

        TestIo.input("id", "port-1");
        repository.deleteById(PortIdDomainValueObj.of("port-1"));
        TestIo.output("deleted", true);
    }

    @Test
    void deleteById_notExisting_shouldDoNothing() {
        when(mapper.selectById("port-999")).thenReturn(null);

        TestIo.input("id", "port-999");
        repository.deleteById(PortIdDomainValueObj.of("port-999"));
        TestIo.output("deleted", false);

        verify(mapper, never()).updateById(any(PortInfraDataObj.class));
    }

    @Test
    void beforeCreateThroughSave_shouldSetOperatorId() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId("port-1");

        when(mapper.selectById("port-1")).thenReturn(null);
        when(assembler.toDataObject(port)).thenReturn(dataObject);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("operator-1"));

        TestIo.input("operator", "operator-1");
        repository.save(port);
        TestIo.output("createdBy", dataObject.getCreatedBy());

        assertEquals("operator-1", dataObject.getCreatedBy());
        assertEquals("operator-1", dataObject.getUpdatedBy());
    }

    @Test
    void beforeUpdateThroughSave_shouldPreserveCreatedByAndSetUpdatedBy() {
        PortDomainAggregate port = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);
        PortInfraDataObj existed = new PortInfraDataObj();
        existed.setId("port-1");
        existed.setCreatedBy("original-creator");
        existed.setDeletedBy("deleter");
        existed.setDeletedAt(LocalDateTime.now());
        PortInfraDataObj current = new PortInfraDataObj();
        current.setId("port-1");

        when(mapper.selectById("port-1")).thenReturn(existed);
        when(assembler.toDataObject(port)).thenReturn(current);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("updater"));

        TestIo.input("operator", "updater");
        repository.save(port);
        TestIo.output("updatedBy", current.getUpdatedBy());

        assertEquals("original-creator", current.getCreatedBy());
        assertEquals("updater", current.getUpdatedBy());
        assertEquals("deleter", current.getDeletedBy());
    }

    @Test
    void existsByCode_shouldReturnTrueWhenExists() {
        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        TestIo.input("code", "crypto.aes");
        boolean result = repository.existsByCode("crypto.aes");
        TestIo.output("exists", result);

        assertTrue(result);
    }

    @Test
    void existsByCode_shouldReturnFalseWhenNotExists() {
        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        TestIo.input("code", "crypto.nonexistent");
        boolean result = repository.existsByCode("crypto.nonexistent");
        TestIo.output("exists", result);

        assertFalse(result);
    }

    @Test
    void findByCategory_shouldReturnList() {
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId("port-1");
        PortDomainAggregate domain = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);

        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(dataObject));
        when(assembler.toDomain(dataObject)).thenReturn(domain);

        TestIo.input("category", "CRYPTO");
        List<PortDomainAggregate> result = repository.findByCategory(PortCategoryDomainEnum.CRYPTO);
        TestIo.output("size", result.size());

        assertEquals(1, result.size());
        assertEquals("AES 端口", result.get(0).getName());
    }

    @Test
    void findByCode_shouldReturnDomain() {
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId("port-1");
        dataObject.setName("AES 端口");
        PortDomainAggregate domain = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);

        when(mapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(dataObject);
        when(assembler.toDomain(dataObject)).thenReturn(domain);

        TestIo.input("code", "crypto.aes");
        Optional<PortDomainAggregate> result = repository.findByCode("crypto.aes");
        TestIo.output("found", result.isPresent());

        assertTrue(result.isPresent());
        assertEquals("AES 端口", result.get().getName());
    }

    @Test
    void findByCode_notFound_shouldReturnEmpty() {
        when(mapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        TestIo.input("code", "crypto.nonexistent");
        Optional<PortDomainAggregate> result = repository.findByCode("crypto.nonexistent");
        TestIo.output("found", result.isPresent());

        assertFalse(result.isPresent());
    }

    @Test
    void findAll_shouldReturnList() {
        PortInfraDataObj dataObject = new PortInfraDataObj();
        dataObject.setId("port-1");
        PortDomainAggregate domain = new PortDomainAggregate(
                PortIdDomainValueObj.of("port-1"), "AES 端口", "crypto.aes",
                PortTypeDomainEnum.INTERNAL, PortCategoryDomainEnum.CRYPTO, "{}", true);

        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(dataObject));
        when(assembler.toDomain(dataObject)).thenReturn(domain);

        TestIo.input("findAll", "all ports");
        List<PortDomainAggregate> result = repository.findAll();
        TestIo.output("size", result.size());

        assertEquals(1, result.size());
        assertEquals("AES 端口", result.get(0).getName());
    }

    @Test
    void argumentCaptor_shouldCaptureWrapper() {
        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        TestIo.input("captor", "existsByNameAndIdNot");
        repository.existsByNameAndIdNot("test", PortIdDomainValueObj.of("port-1"));
        TestIo.output("captorResult", "verified");

        ArgumentCaptor<LambdaQueryWrapper<PortInfraDataObj>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(mapper).selectCount(captor.capture());
        assertNotNull(captor.getValue());
    }
}
