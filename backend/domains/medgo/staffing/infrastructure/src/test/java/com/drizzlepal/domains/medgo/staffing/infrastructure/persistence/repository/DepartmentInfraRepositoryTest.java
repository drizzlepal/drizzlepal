package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DepartmentDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DepartmentInfraDataObj;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DepartmentIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.assembler.DepartmentInfraAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper.DepartmentInfraMapper;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DepartmentInfraRepositoryTest {

    @Test
    void shouldSaveInsertAndSetCreatedByWhenOperatorPresent() {
        DepartmentInfraMapper mapper = mock(DepartmentInfraMapper.class);
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(mapper.selectById(anyString())).thenReturn(null);
        DepartmentInfraRepository repository = new DepartmentInfraRepository(mapper, assembler,
                tokenContextProvider);
        DepartmentDomainAggregate department = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj("dept-1"), "心内科", "心内", "心血管内科", 1);
        TestIo.input("name", "心内科");
        TestIo.input("operator", "user-1");
        DepartmentDomainAggregate saved = repository.save(department);
        TestIo.output("createdBy", saved.getCreatedBy());
        assertEquals("dept-1", saved.getId().getValue());
        assertEquals("user-1", saved.getCreatedBy());
        verify(mapper).insert(any(DepartmentInfraDataObj.class));
    }

    @Test
    void shouldSaveInsertAndSetCreatedByNullWhenOperatorAbsent() {
        DepartmentInfraMapper mapper = mock(DepartmentInfraMapper.class);
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.empty());
        when(mapper.selectById(anyString())).thenReturn(null);
        DepartmentInfraRepository repository = new DepartmentInfraRepository(mapper, assembler,
                tokenContextProvider);
        DepartmentDomainAggregate department = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj("dept-2"), "心内科", "心内", "心血管内科", 1);
        TestIo.input("name", "心内科");
        TestIo.input("operator", null);
        DepartmentDomainAggregate saved = repository.save(department);
        TestIo.output("createdBy", saved.getCreatedBy());
        assertNull(saved.getCreatedBy());
        verify(mapper).insert(any(DepartmentInfraDataObj.class));
    }

    @Test
    void shouldSaveUpdateExistedNotDeleted() {
        DepartmentInfraMapper mapper = mock(DepartmentInfraMapper.class);
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        DepartmentInfraDataObj existed = new DepartmentInfraDataObj();
        existed.setId("dept-1");
        existed.setDeleted(Boolean.FALSE);
        existed.setCreatedAt(LocalDateTime.of(2024, 1, 1, 0, 0));
        when(mapper.selectById("dept-1")).thenReturn(existed);
        DepartmentInfraRepository repository = new DepartmentInfraRepository(mapper, assembler,
                tokenContextProvider);
        DepartmentDomainAggregate department = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj("dept-1"), "心内科", "心内", "心血管内科", 1);
        TestIo.input("id", "dept-1");
        TestIo.input("operator", "user-1");
        DepartmentDomainAggregate saved = repository.save(department);
        TestIo.output("updatedBy", saved.getUpdatedBy());
        assertEquals("user-1", saved.getUpdatedBy());
        verify(mapper).updateById(any(DepartmentInfraDataObj.class));
    }

    @Test
    void shouldSaveRestoreSoftDeleted() {
        DepartmentInfraMapper mapper = mock(DepartmentInfraMapper.class);
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        DepartmentInfraDataObj existed = new DepartmentInfraDataObj();
        existed.setId("dept-1");
        existed.setDeleted(Boolean.TRUE);
        existed.setCreatedAt(LocalDateTime.of(2024, 1, 1, 0, 0));
        when(mapper.selectById("dept-1")).thenReturn(existed);
        DepartmentInfraRepository repository = new DepartmentInfraRepository(mapper, assembler,
                tokenContextProvider);
        DepartmentDomainAggregate department = new DepartmentDomainAggregate(
                new DepartmentIdDomainValueObj("dept-1"), "心内科", "心内", "心血管内科", 1);
        TestIo.input("id", "dept-1");
        DepartmentDomainAggregate saved = repository.save(department);
        TestIo.output("deleted", saved.isDeleted());
        assertFalse(saved.isDeleted());
        verify(mapper).updateById(any(DepartmentInfraDataObj.class));
    }

    @Test
    void shouldFindByIdWhenActive() {
        DepartmentInfraMapper mapper = mock(DepartmentInfraMapper.class);
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        DepartmentInfraDataObj dataObject = new DepartmentInfraDataObj();
        dataObject.setId("dept-1");
        dataObject.setName("心内科");
        dataObject.setDeleted(Boolean.FALSE);
        when(mapper.selectById("dept-1")).thenReturn(dataObject);
        DepartmentInfraRepository repository = new DepartmentInfraRepository(mapper, assembler,
                tokenContextProvider);
        TestIo.input("id", "dept-1");
        Optional<DepartmentDomainAggregate> found = repository.findById(new DepartmentIdDomainValueObj("dept-1"));
        TestIo.output("name", found.map(DepartmentDomainAggregate::getName).orElse(null));
        assertTrue(found.isPresent());
        assertEquals("心内科", found.get().getName());
    }

    @Test
    void shouldFindEmptyWhenNotFoundOrDeleted() {
        DepartmentInfraMapper mapper = mock(DepartmentInfraMapper.class);
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        DepartmentInfraDataObj deleted = new DepartmentInfraDataObj();
        deleted.setId("dept-1");
        deleted.setName("心内科");
        deleted.setDeleted(Boolean.TRUE);
        when(mapper.selectById("dept-1")).thenReturn(deleted);
        when(mapper.selectById("unknown")).thenReturn(null);
        DepartmentInfraRepository repository = new DepartmentInfraRepository(mapper, assembler,
                tokenContextProvider);
        TestIo.input("id", "dept-1");
        TestIo.output("present", repository.findById(new DepartmentIdDomainValueObj("dept-1")).isPresent());
        assertFalse(repository.findById(new DepartmentIdDomainValueObj("dept-1")).isPresent());
        assertFalse(repository.findById(new DepartmentIdDomainValueObj("unknown")).isPresent());
    }

    @Test
    void shouldDeleteByIdWhenActive() {
        DepartmentInfraMapper mapper = mock(DepartmentInfraMapper.class);
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        DepartmentInfraDataObj dataObject = new DepartmentInfraDataObj();
        dataObject.setId("dept-1");
        dataObject.setName("心内科");
        dataObject.setDeleted(Boolean.FALSE);
        when(mapper.selectById("dept-1")).thenReturn(dataObject);
        DepartmentInfraRepository repository = new DepartmentInfraRepository(mapper, assembler,
                tokenContextProvider);
        TestIo.input("id", "dept-1");
        repository.deleteById(new DepartmentIdDomainValueObj("dept-1"));
        TestIo.output("deleted", true);
        verify(mapper).updateById(any(DepartmentInfraDataObj.class));
    }

    @Test
    void shouldDoNothingWhenDeleteByIdNotFound() {
        DepartmentInfraMapper mapper = mock(DepartmentInfraMapper.class);
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(mapper.selectById("unknown")).thenReturn(null);
        DepartmentInfraRepository repository = new DepartmentInfraRepository(mapper, assembler,
                tokenContextProvider);
        TestIo.input("id", "unknown");
        repository.deleteById(new DepartmentIdDomainValueObj("unknown"));
        TestIo.output("updateCalled", false);
        verify(mapper, never()).updateById(any(DepartmentInfraDataObj.class));
    }

    @Test
    void shouldExistsByNameAndIdNot() {
        DepartmentInfraMapper mapper = mock(DepartmentInfraMapper.class);
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(mapper.selectCount(any())).thenReturn(1L);
        DepartmentInfraRepository repository = new DepartmentInfraRepository(mapper, assembler,
                tokenContextProvider);
        TestIo.input("name", "心内科");
        TestIo.input("selfId", null);
        assertTrue(repository.existsByNameAndIdNot("心内科", null));
        TestIo.input("selfId", "dept-1");
        assertTrue(repository.existsByNameAndIdNot("心内科", "dept-1"));
        verify(mapper, times(2)).selectCount(any());
    }

    @Test
    void shouldListByIds() {
        DepartmentInfraMapper mapper = mock(DepartmentInfraMapper.class);
        DepartmentInfraAssembler assembler = new DepartmentInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        DepartmentInfraDataObj dataObject = new DepartmentInfraDataObj();
        dataObject.setId("dept-1");
        dataObject.setName("心内科");
        dataObject.setDeleted(Boolean.FALSE);
        when(mapper.selectList(any())).thenReturn(List.of(dataObject));
        DepartmentInfraRepository repository = new DepartmentInfraRepository(mapper, assembler,
                tokenContextProvider);
        TestIo.input("deptIds", List.of("dept-1"));
        List<DepartmentDomainAggregate> list = repository.listByIds(Set.of("dept-1"));
        TestIo.output("size", list.size());
        assertEquals(1, list.size());
        assertEquals("心内科", list.get(0).getName());
        verify(mapper).selectList(any());
    }

}
