package com.drizzlepal.domains.medgo.shift.infrastructure.persistence.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shift.infrastructure.assembler.DoctorShiftInfraAssembler;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShiftDomainAggregate;
import com.drizzlepal.domains.medgo.shift.domain.model.enums.ShiftStatusDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftIdDomainValueObj;
import com.drizzlepal.domains.medgo.shift.domain.port.StaffingQueryPortDomainPort;
import com.drizzlepal.domains.medgo.shift.domain.repository.DoctorShiftRepositoryDomainRepository;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.dataobject.DoctorShiftInfraDataObj;
import com.drizzlepal.domains.medgo.shift.infrastructure.persistence.mapper.DoctorShiftInfraMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DoctorShiftInfraRepositoryTest {

    private static final String SHIFT_ID = "shift-1";
    private static final String DOCTOR_ID = "doctor-1";
    private static final String DEPT_ID = "dept-1";

    private DoctorShiftInfraDataObj newDataObject() {
        DoctorShiftInfraDataObj dataObject = new DoctorShiftInfraDataObj();
        dataObject.setId(SHIFT_ID);
        dataObject.setDoctorId(DOCTOR_ID);
        dataObject.setDeptId(DEPT_ID);
        dataObject.setShiftDate(LocalDate.of(2026, 8, 13));
        dataObject.setPeriod("MORNING");
        dataObject.setTimeRange("08:00-12:00");
        dataObject.setFee(new BigDecimal("45.00"));
        dataObject.setTotalQuota(20);
        dataObject.setBookedQuota(3);
        dataObject.setStatus("OPEN");
        return dataObject;
    }

    private DoctorShiftDomainAggregate newAggregate() {
        DoctorShiftDomainAggregate shift = new DoctorShiftDomainAggregate(
                new DoctorShiftIdDomainValueObj(SHIFT_ID), DOCTOR_ID, DEPT_ID,
                LocalDate.of(2026, 8, 13), SlotPeriodDomainEnum.MORNING, "08:00-12:00",
                new BigDecimal("45.00"), 20);
        shift.restore(3, ShiftStatusDomainEnum.OPEN);
        return shift;
    }

    @Test
    void save_shouldConvertAndPersistThenReturnDomain() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);

        DoctorShiftDomainAggregate shift = newAggregate();
        when(mapper.selectById(SHIFT_ID)).thenReturn(null);

        TestIo.input("shiftId", shift.getId().getValue());
        DoctorShiftDomainAggregate result = repository.save(shift);
        TestIo.output("doctorId", result.getDoctorId());

        assertNotNull(result);
        assertEquals(SHIFT_ID, result.getId().getValue());
        assertEquals(DOCTOR_ID, result.getDoctorId());
        verify(mapper).insert(any(DoctorShiftInfraDataObj.class));
    }

    @Test
    void save_insertPath_shouldSetCreatedBy() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("operator-1"));
        when(mapper.selectById(SHIFT_ID)).thenReturn(null);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);

        TestIo.input("doctorId", DOCTOR_ID);
        DoctorShiftDomainAggregate result = repository.save(newAggregate());
        TestIo.output("createdBy", result.getCreatedBy());

        assertEquals("operator-1", result.getCreatedBy());
        verify(mapper).insert(any(DoctorShiftInfraDataObj.class));
    }

    @Test
    void save_updatePath_shouldSetUpdatedBy() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        when(tokenContextProvider.getUserId()).thenReturn(Optional.of("operator-1"));
        DoctorShiftInfraDataObj existed = newDataObject();
        existed.setDeleted(Boolean.FALSE);
        when(mapper.selectById(SHIFT_ID)).thenReturn(existed);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);

        TestIo.input("doctorId", DOCTOR_ID);
        DoctorShiftDomainAggregate result = repository.save(newAggregate());
        TestIo.output("updatedBy", result.getUpdatedBy());

        assertEquals("operator-1", result.getUpdatedBy());
        verify(mapper).updateById(any(DoctorShiftInfraDataObj.class));
    }

    @Test
    void findById_shouldMapDataObjectToDomain() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);
        when(mapper.selectById(SHIFT_ID)).thenReturn(newDataObject());

        TestIo.input("shiftId", SHIFT_ID);
        Optional<DoctorShiftDomainAggregate> result = repository.findById(new DoctorShiftIdDomainValueObj(SHIFT_ID));
        TestIo.output("present", result.isPresent());

        assertTrue(result.isPresent());
        assertEquals(DOCTOR_ID, result.get().getDoctorId());
        assertEquals(ShiftStatusDomainEnum.OPEN, result.get().getStatus());
    }

    @Test
    void deleteById_shouldSoftDeleteWhenFound() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);
        when(mapper.selectById(SHIFT_ID)).thenReturn(newDataObject());

        TestIo.input("shiftId", SHIFT_ID);
        repository.deleteById(new DoctorShiftIdDomainValueObj(SHIFT_ID));
        TestIo.output("softDeleted", Boolean.TRUE);

        verify(mapper, times(1)).updateById(any(DoctorShiftInfraDataObj.class));
    }

    @Test
    void findByDoctorIdAndDate_shouldMapRecordsToDomains() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);
        List<DoctorShiftInfraDataObj> records = new ArrayList<>();
        records.add(newDataObject());
        when(mapper.selectList(any(QueryWrapper.class))).thenReturn(records);
        when(staffingQueryPort.findDoctor(DOCTOR_ID)).thenReturn(Optional.empty());
        when(staffingQueryPort.findDepartmentName(DEPT_ID)).thenReturn(Optional.of("内科"));

        TestIo.input("doctorId", DOCTOR_ID);
        List<DoctorShiftDomainAggregate> result = repository.findByDoctorIdAndDate(DOCTOR_ID, LocalDate.of(2026, 8, 13));
        TestIo.output("size", result.size());

        assertEquals(1, result.size());
        assertEquals(DOCTOR_ID, result.get(0).getDoctorId());
    }

    @Test
    void existsByDoctorIdAndDateAndPeriod_shouldReturnTrueAndFalse() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);
        when(mapper.selectCount(any(QueryWrapper.class))).thenReturn(1L).thenReturn(0L);

        TestIo.input("doctorId", DOCTOR_ID);
        boolean exists = repository.existsByDoctorIdAndDateAndPeriod(DOCTOR_ID, LocalDate.of(2026, 8, 13),
                SlotPeriodDomainEnum.MORNING);
        TestIo.output("exists", exists);
        assertTrue(exists);

        boolean notExists = repository.existsByDoctorIdAndDateAndPeriod(DOCTOR_ID, LocalDate.of(2026, 8, 14),
                SlotPeriodDomainEnum.AFTERNOON);
        TestIo.output("existsAgain", notExists);
        assertFalse(notExists);
    }

    @Test
    void tryOccupy_shouldReturnTrueWhenUpdated() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);
        when(mapper.update(eq(null), any(UpdateWrapper.class))).thenReturn(1);

        TestIo.input("shiftId", SHIFT_ID);
        boolean occupied = repository.tryOccupy(SHIFT_ID);
        TestIo.output("occupied", occupied);

        assertTrue(occupied);
    }

    @Test
    void tryOccupy_shouldReturnFalseWhenNotUpdated() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);
        when(mapper.update(eq(null), any(UpdateWrapper.class))).thenReturn(0);

        TestIo.input("shiftId", SHIFT_ID);
        boolean occupied = repository.tryOccupy(SHIFT_ID);
        TestIo.output("occupied", occupied);

        assertFalse(occupied);
    }

    @Test
    void release_shouldCallMapperUpdate() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);
        when(mapper.update(eq(null), any(UpdateWrapper.class))).thenReturn(1);

        TestIo.input("shiftId", SHIFT_ID);
        repository.release(SHIFT_ID);
        TestIo.output("released", Boolean.TRUE);

        verify(mapper).update(eq(null), any(UpdateWrapper.class));
    }

    @Test
    void page_shouldReturnPageResultWithCriteria() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);
        Page<DoctorShiftInfraDataObj> mpPage = new Page<>(1, 10);
        List<DoctorShiftInfraDataObj> records = new ArrayList<>();
        records.add(newDataObject());
        mpPage.setRecords(records);
        mpPage.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any(QueryWrapper.class))).thenReturn(mpPage);
        when(staffingQueryPort.findDoctor(DOCTOR_ID)).thenReturn(Optional.empty());
        when(staffingQueryPort.findDepartmentName(DEPT_ID)).thenReturn(Optional.of("内科"));

        TestIo.input("doctorId", DOCTOR_ID);
        PageResult<DoctorShiftDomainAggregate> result = repository.page(DOCTOR_ID, DEPT_ID,
                LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 31), 1, 10);
        TestIo.output("total", result.getTotal());

        assertEquals(1L, result.getTotal());
        assertEquals(1, result.getRecords().size());
        assertEquals(DOCTOR_ID, result.getRecords().get(0).getDoctorId());
    }

    @Test
    void page_withAllNullCriteria_shouldStillReturnPageResult() {
        DoctorShiftInfraMapper mapper = mock(DoctorShiftInfraMapper.class);
        TokenContextProvider tokenContextProvider = mock(TokenContextProvider.class);
        StaffingQueryPortDomainPort staffingQueryPort = mock(StaffingQueryPortDomainPort.class);
        DoctorShiftInfraRepository repository = new DoctorShiftInfraRepository(
                mapper, new DoctorShiftInfraAssembler(), tokenContextProvider, staffingQueryPort);
        Page<DoctorShiftInfraDataObj> mpPage = new Page<>(2, 20);
        mpPage.setRecords(new ArrayList<>());
        mpPage.setTotal(0L);
        when(mapper.selectPage(any(Page.class), any(QueryWrapper.class))).thenReturn(mpPage);

        TestIo.input("page", 2);
        PageResult<DoctorShiftDomainAggregate> result = repository.page(null, null, null, null, 2, 20);
        TestIo.output("total", result.getTotal());

        assertEquals(0L, result.getTotal());
        assertEquals(0, result.getRecords().size());
    }
}
