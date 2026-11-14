package com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.medgo.staffing.domain.model.aggregate.DoctorDomainAggregate;
import com.drizzlepal.domains.medgo.staffing.domain.model.valueobject.DoctorIdDomainValueObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.assembler.DoctorInfraAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.dataobject.DoctorInfraDataObj;
import com.drizzlepal.domains.medgo.staffing.infrastructure.persistence.mapper.DoctorInfraMapper;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DoctorInfraRepositoryTest {

    @Test
    void shouldSaveInsertAndSetCreatedByWhenOperatorPresent() {
        DoctorInfraMapper mapper = mock(DoctorInfraMapper.class);
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        when(mapper.selectById(anyString())).thenReturn(null);
        DoctorInfraRepository repository = new DoctorInfraRepository(mapper, assembler, tokenContextProvider);
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(
                new DoctorIdDomainValueObj("doctor-1"), "dept-1", "张三", null, List.of(), "intro", "avatar", true,
                "studio-1");
        TestIo.input("name", "张三");
        TestIo.input("operator", "user-1");
        DoctorDomainAggregate saved = repository.save(doctor);
        TestIo.output("createdBy", saved.getCreatedBy());
        assertEquals("doctor-1", saved.getId().getValue());
        assertEquals("user-1", saved.getCreatedBy());
        verify(mapper).insert(any(DoctorInfraDataObj.class));
    }

    @Test
    void shouldSaveUpdateExistedNotDeleted() {
        DoctorInfraMapper mapper = mock(DoctorInfraMapper.class);
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        DoctorInfraDataObj existed = new DoctorInfraDataObj();
        existed.setId("doctor-1");
        existed.setDeleted(Boolean.FALSE);
        existed.setCreatedAt(LocalDateTime.of(2024, 1, 1, 0, 0));
        when(mapper.selectById("doctor-1")).thenReturn(existed);
        DoctorInfraRepository repository = new DoctorInfraRepository(mapper, assembler, tokenContextProvider);
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(
                new DoctorIdDomainValueObj("doctor-1"), "dept-1", "张三", null, List.of(), "intro", "avatar", true,
                "studio-1");
        TestIo.input("id", "doctor-1");
        TestIo.input("operator", "user-1");
        DoctorDomainAggregate saved = repository.save(doctor);
        TestIo.output("updatedBy", saved.getUpdatedBy());
        assertEquals("user-1", saved.getUpdatedBy());
        verify(mapper).updateById(any(DoctorInfraDataObj.class));
    }

    @Test
    void shouldSaveRestoreSoftDeleted() {
        DoctorInfraMapper mapper = mock(DoctorInfraMapper.class);
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("user-1"));
        DoctorInfraDataObj existed = new DoctorInfraDataObj();
        existed.setId("doctor-1");
        existed.setDeleted(Boolean.TRUE);
        existed.setCreatedAt(LocalDateTime.of(2024, 1, 1, 0, 0));
        when(mapper.selectById("doctor-1")).thenReturn(existed);
        DoctorInfraRepository repository = new DoctorInfraRepository(mapper, assembler, tokenContextProvider);
        DoctorDomainAggregate doctor = new DoctorDomainAggregate(
                new DoctorIdDomainValueObj("doctor-1"), "dept-1", "张三", null, List.of(), "intro", "avatar", true,
                "studio-1");
        TestIo.input("id", "doctor-1");
        DoctorDomainAggregate saved = repository.save(doctor);
        TestIo.output("deleted", saved.isDeleted());
        assertFalse(saved.isDeleted());
        verify(mapper).updateById(any(DoctorInfraDataObj.class));
    }

    @Test
    void shouldFindByIdWhenActive() {
        DoctorInfraMapper mapper = mock(DoctorInfraMapper.class);
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        dataObject.setId("doctor-1");
        dataObject.setDeptId("dept-1");
        dataObject.setName("张三");
        dataObject.setDeleted(Boolean.FALSE);
        when(mapper.selectById("doctor-1")).thenReturn(dataObject);
        DoctorInfraRepository repository = new DoctorInfraRepository(mapper, assembler, tokenContextProvider);
        TestIo.input("id", "doctor-1");
        Optional<DoctorDomainAggregate> found = repository.findById(new DoctorIdDomainValueObj("doctor-1"));
        TestIo.output("name", found.map(DoctorDomainAggregate::getName).orElse(null));
        assertTrue(found.isPresent());
        assertEquals("张三", found.get().getName());
    }

    @Test
    void shouldFindEmptyWhenNotFoundOrDeleted() {
        DoctorInfraMapper mapper = mock(DoctorInfraMapper.class);
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        DoctorInfraDataObj deleted = new DoctorInfraDataObj();
        deleted.setId("doctor-1");
        deleted.setName("张三");
        deleted.setDeleted(Boolean.TRUE);
        when(mapper.selectById("doctor-1")).thenReturn(deleted);
        when(mapper.selectById("unknown")).thenReturn(null);
        DoctorInfraRepository repository = new DoctorInfraRepository(mapper, assembler, tokenContextProvider);
        TestIo.input("id", "doctor-1");
        TestIo.output("present", repository.findById(new DoctorIdDomainValueObj("doctor-1")).isPresent());
        assertFalse(repository.findById(new DoctorIdDomainValueObj("doctor-1")).isPresent());
        assertFalse(repository.findById(new DoctorIdDomainValueObj("unknown")).isPresent());
    }

    @Test
    void shouldDeleteByIdWhenActive() {
        DoctorInfraMapper mapper = mock(DoctorInfraMapper.class);
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        DoctorInfraDataObj dataObject = new DoctorInfraDataObj();
        dataObject.setId("doctor-1");
        dataObject.setDeptId("dept-1");
        dataObject.setName("张三");
        dataObject.setDeleted(Boolean.FALSE);
        when(mapper.selectById("doctor-1")).thenReturn(dataObject);
        DoctorInfraRepository repository = new DoctorInfraRepository(mapper, assembler, tokenContextProvider);
        TestIo.input("id", "doctor-1");
        repository.deleteById(new DoctorIdDomainValueObj("doctor-1"));
        TestIo.output("deleted", true);
        verify(mapper).updateById(any(DoctorInfraDataObj.class));
    }

    @Test
    void shouldDoNothingWhenDeleteByIdNotFound() {
        DoctorInfraMapper mapper = mock(DoctorInfraMapper.class);
        DoctorInfraAssembler assembler = new DoctorInfraAssembler();
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        when(mapper.selectById("unknown")).thenReturn(null);
        DoctorInfraRepository repository = new DoctorInfraRepository(mapper, assembler, tokenContextProvider);
        TestIo.input("id", "unknown");
        repository.deleteById(new DoctorIdDomainValueObj("unknown"));
        TestIo.output("updateCalled", false);
        verify(mapper, never()).updateById(any(DoctorInfraDataObj.class));
    }

}
