package com.drizzlepal.domains.medgo.registration.infrastructure.persistence.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.registration.domain.model.aggregate.RegistrationOrderDomainAggregate;
import com.drizzlepal.domains.medgo.registration.domain.model.enums.RegistrationStatusDomainEnum;
import com.drizzlepal.domains.medgo.registration.domain.model.valueobject.RegistrationOrderIdDomainValueObj;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.GenderDomainEnum;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.registration.infrastructure.assembler.RegistrationOrderInfraAssembler;
import com.drizzlepal.domains.medgo.registration.infrastructure.persistence.dataobject.RegistrationOrderInfraDataObj;
import com.drizzlepal.domains.medgo.registration.infrastructure.persistence.mapper.RegistrationOrderInfraMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link RegistrationOrderInfraRepository} 单测：Mockito mock Mapper，覆盖 upsert 的
 * insert/更新三条分支、查询的命中/不存在/软删除、以及分页列表的全部可选条件分支。
 */
class RegistrationOrderInfraRepositoryTest {

    private static final String ORDER_ID = "id-1";
    private static final String SHIFT_ID = "shift-1";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    private RegistrationOrderDomainAggregate newOrder(String id) {
        return new RegistrationOrderDomainAggregate(
                new RegistrationOrderIdDomainValueObj(id), "SN-1", "session-1", "张三", "13800000000",
                "110101199001011234", GenderDomainEnum.MALE, "dept-1", "内科", "doctor-1", "李医生", "主治医师",
                SHIFT_ID, LocalDate.of(2026, 3, 3), SlotPeriodDomainEnum.MORNING, new BigDecimal("50.00"), "备注");
    }

    private RegistrationOrderInfraDataObj activeDataObject() {
        RegistrationOrderInfraDataObj dataObject = new RegistrationOrderInfraDataObj();
        dataObject.setId(ORDER_ID);
        dataObject.setSerialNo("SN-1");
        dataObject.setSessionId("session-1");
        dataObject.setPatientName("张三");
        dataObject.setDeleted(Boolean.FALSE);
        dataObject.setCreatedAt(NOW);
        dataObject.setUpdatedAt(NOW);
        return dataObject;
    }

    private RegistrationOrderInfraDataObj deletedDataObject() {
        RegistrationOrderInfraDataObj dataObject = activeDataObject();
        dataObject.setDeleted(Boolean.TRUE);
        return dataObject;
    }

    private Page<RegistrationOrderInfraDataObj> pageResult() {
        Page<RegistrationOrderInfraDataObj> page = new Page<>(1, 20);
        page.setRecords(List.of(activeDataObject()));
        page.setTotal(1);
        return page;
    }

    @Test
    void save_shouldInsertWhenNotExist() {
        TestIo.input("scenario", "主键不存在时走 insert 分支");

        RegistrationOrderInfraMapper mapper = org.mockito.Mockito.mock(RegistrationOrderInfraMapper.class);
        when(mapper.selectById(ORDER_ID)).thenReturn(null);
        RegistrationOrderInfraRepository repository = new RegistrationOrderInfraRepository(mapper,
                new RegistrationOrderInfraAssembler());

        RegistrationOrderDomainAggregate result = repository.save(newOrder(ORDER_ID));

        verify(mapper).insert(any(RegistrationOrderInfraDataObj.class));
        verify(mapper, never()).updateById(any(RegistrationOrderInfraDataObj.class));
        org.junit.jupiter.api.Assertions.assertEquals(ORDER_ID, result.getId().getValue());

        TestIo.output("result", "insertCalled=true,updateByIdCalled=false,id=" + result.getId().getValue());
    }

    @Test
    void save_shouldUpdateWhenExistedDeleted() {
        TestIo.input("scenario", "主键存在且已软删除时走更新（复活）分支");

        RegistrationOrderInfraMapper mapper = org.mockito.Mockito.mock(RegistrationOrderInfraMapper.class);
        when(mapper.selectById(ORDER_ID)).thenReturn(deletedDataObject());
        RegistrationOrderInfraRepository repository = new RegistrationOrderInfraRepository(mapper,
                new RegistrationOrderInfraAssembler());

        repository.save(newOrder(ORDER_ID));

        verify(mapper).updateById(any(RegistrationOrderInfraDataObj.class));
        verify(mapper, never()).insert(any(RegistrationOrderInfraDataObj.class));

        TestIo.output("result", "insertCalled=false,updateByIdCalled=true,existedDeleted=true");
    }

    @Test
    void save_shouldUpdateWhenExistedActive() {
        TestIo.input("scenario", "主键存在且未软删除时走更新（保留 createdAt/deleted）分支");

        RegistrationOrderInfraMapper mapper = org.mockito.Mockito.mock(RegistrationOrderInfraMapper.class);
        when(mapper.selectById(ORDER_ID)).thenReturn(activeDataObject());
        RegistrationOrderInfraRepository repository = new RegistrationOrderInfraRepository(mapper,
                new RegistrationOrderInfraAssembler());

        repository.save(newOrder(ORDER_ID));

        verify(mapper).updateById(any(RegistrationOrderInfraDataObj.class));
        verify(mapper, never()).insert(any(RegistrationOrderInfraDataObj.class));

        TestIo.output("result", "insertCalled=false,updateByIdCalled=true,existedDeleted=false");
    }

    @Test
    void findById_shouldReturnAggregateWhenActive() {
        TestIo.input("scenario", "未软删除记录按 id 查询返回聚合");

        RegistrationOrderInfraMapper mapper = org.mockito.Mockito.mock(RegistrationOrderInfraMapper.class);
        when(mapper.selectById(ORDER_ID)).thenReturn(activeDataObject());
        RegistrationOrderInfraRepository repository = new RegistrationOrderInfraRepository(mapper,
                new RegistrationOrderInfraAssembler());

        Optional<RegistrationOrderDomainAggregate> result = repository
                .findById(new RegistrationOrderIdDomainValueObj(ORDER_ID));

        org.junit.jupiter.api.Assertions.assertTrue(result.isPresent());
        org.junit.jupiter.api.Assertions.assertEquals(ORDER_ID, result.get().getId().getValue());

        TestIo.output("result", "present=true,id=" + result.get().getId().getValue());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExist() {
        TestIo.input("scenario", "不存在记录返回空 Optional");

        RegistrationOrderInfraMapper mapper = org.mockito.Mockito.mock(RegistrationOrderInfraMapper.class);
        when(mapper.selectById(ORDER_ID)).thenReturn(null);
        RegistrationOrderInfraRepository repository = new RegistrationOrderInfraRepository(mapper,
                new RegistrationOrderInfraAssembler());

        Optional<RegistrationOrderDomainAggregate> result = repository
                .findById(new RegistrationOrderIdDomainValueObj(ORDER_ID));

        org.junit.jupiter.api.Assertions.assertFalse(result.isPresent());

        TestIo.output("result", "present=false");
    }

    @Test
    void findById_shouldReturnEmptyWhenSoftDeleted() {
        TestIo.input("scenario", "已软删除记录返回空 Optional");

        RegistrationOrderInfraMapper mapper = org.mockito.Mockito.mock(RegistrationOrderInfraMapper.class);
        when(mapper.selectById(ORDER_ID)).thenReturn(deletedDataObject());
        RegistrationOrderInfraRepository repository = new RegistrationOrderInfraRepository(mapper,
                new RegistrationOrderInfraAssembler());

        Optional<RegistrationOrderDomainAggregate> result = repository
                .findById(new RegistrationOrderIdDomainValueObj(ORDER_ID));

        org.junit.jupiter.api.Assertions.assertFalse(result.isPresent());

        TestIo.output("result", "present=false");
    }

    @Test
    void findByShiftIdAndStatusIn_shouldCoverEmptyAndNonEmptyStatuses() {
        TestIo.input("scenario", "状态列表为空与非空均走 selectList 分支");

        RegistrationOrderInfraMapper mapper = org.mockito.Mockito.mock(RegistrationOrderInfraMapper.class);
        when(mapper.selectList(any())).thenReturn(List.of(activeDataObject()));
        RegistrationOrderInfraRepository repository = new RegistrationOrderInfraRepository(mapper,
                new RegistrationOrderInfraAssembler());

        List<RegistrationOrderDomainAggregate> nonEmpty = repository.findByShiftIdAndStatusIn(SHIFT_ID,
                List.of(RegistrationStatusDomainEnum.PENDING, RegistrationStatusDomainEnum.PAID));
        List<RegistrationOrderDomainAggregate> emptyStatuses = repository.findByShiftIdAndStatusIn(SHIFT_ID, List.of());

        org.junit.jupiter.api.Assertions.assertEquals(1, nonEmpty.size());
        // Mapper 被 stub 为固定返回，空状态列表下 selectList 仍被调用（wrapper.in 空列表分支已覆盖）
        org.junit.jupiter.api.Assertions.assertEquals(1, emptyStatuses.size());

        TestIo.output("result", "nonEmptySize=" + nonEmpty.size() + ", emptyStatusesSize=" + emptyStatuses.size());
    }

    @Test
    void listBySession_shouldCoverStatusAndDateConditions() {
        TestIo.input("scenario", "分页查询覆盖状态为空/非空、起始日期为空/非空分支");

        RegistrationOrderInfraMapper mapper = org.mockito.Mockito.mock(RegistrationOrderInfraMapper.class);
        when(mapper.selectPage(any(), any())).thenReturn(pageResult());
        RegistrationOrderInfraRepository repository = new RegistrationOrderInfraRepository(mapper,
                new RegistrationOrderInfraAssembler());

        PageResult<RegistrationOrderDomainAggregate> emptyStatus = repository.listBySession("session-1", Set.of(),
                null, 1, 20);
        PageResult<RegistrationOrderDomainAggregate> withStatus = repository.listBySession("session-1",
                Set.of(RegistrationStatusDomainEnum.PENDING), LocalDate.of(2026, 1, 1), 1, 20);

        org.junit.jupiter.api.Assertions.assertEquals(1, emptyStatus.getTotal());
        org.junit.jupiter.api.Assertions.assertEquals(1, withStatus.getTotal());

        TestIo.output("result", "emptyStatusTotal=" + emptyStatus.getTotal() + ", withStatusTotal="
                + withStatus.getTotal());
    }

    @Test
    void page_shouldCoverAllOptionalConditions() {
        TestIo.input("scenario", "后台分页覆盖关键词/状态/科室/日期全部可选条件分支");

        RegistrationOrderInfraMapper mapper = org.mockito.Mockito.mock(RegistrationOrderInfraMapper.class);
        when(mapper.selectPage(any(), any())).thenReturn(pageResult());
        RegistrationOrderInfraRepository repository = new RegistrationOrderInfraRepository(mapper,
                new RegistrationOrderInfraAssembler());

        PageResult<RegistrationOrderDomainAggregate> base = repository.page(null, null, null, null, 1, 20);
        PageResult<RegistrationOrderDomainAggregate> keyword = repository.page("张三", null, null, null, 1, 20);
        PageResult<RegistrationOrderDomainAggregate> status = repository.page(null,
                RegistrationStatusDomainEnum.PENDING, null, null, 1, 20);
        PageResult<RegistrationOrderDomainAggregate> dept = repository.page(null, null, "dept-1", null, 1, 20);
        PageResult<RegistrationOrderDomainAggregate> date = repository.page(null, null, null,
                LocalDate.of(2026, 1, 1), 1, 20);

        org.junit.jupiter.api.Assertions.assertEquals(1, base.getTotal());
        org.junit.jupiter.api.Assertions.assertEquals(1, keyword.getTotal());
        org.junit.jupiter.api.Assertions.assertEquals(1, status.getTotal());
        org.junit.jupiter.api.Assertions.assertEquals(1, dept.getTotal());
        org.junit.jupiter.api.Assertions.assertEquals(1, date.getTotal());

        TestIo.output("result", "baseTotal=" + base.getTotal() + ", keywordTotal=" + keyword.getTotal()
                + ", statusTotal=" + status.getTotal() + ", deptTotal=" + dept.getTotal() + ", dateTotal="
                + date.getTotal());
    }

}
