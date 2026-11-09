package com.drizzlepal.domains.medgo.shift.domain.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriodDomainEnum;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShiftDomainAggregate;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftIdDomainValueObj;

public interface DoctorShiftRepositoryDomainRepository extends DomainRepository {

    /** 保存号源排班。 */
    DoctorShiftDomainAggregate save(DoctorShiftDomainAggregate shift);

    /** 按 ID 查找号源排班。 */
    Optional<DoctorShiftDomainAggregate> findById(DoctorShiftIdDomainValueObj id);

    /** 按 ID 删除号源排班。 */
    void deleteById(DoctorShiftIdDomainValueObj id);

    /** 按医生和日期查找号源排班列表。 */
    List<DoctorShiftDomainAggregate> findByDoctorIdAndDate(String doctorId, LocalDate date);

    /** 判断医生在指定日期和午别是否已有排班。 */
    boolean existsByDoctorIdAndDateAndPeriod(String doctorId, LocalDate date, SlotPeriodDomainEnum period);

    /** 原子占用一个号源：仅当排班开放且有余量时成功。 */
    boolean tryOccupy(String shiftId);

    /** 原子释放一个号源（不小于零）。 */
    void release(String shiftId);

    /** 按区间分页查询号源排班；dateFrom 与 dateTo 为空时忽略对应边界。 */
    PageResult<DoctorShiftDomainAggregate> page(String doctorId, String deptId, LocalDate dateFrom, LocalDate dateTo,
            int page, int size);

}