package com.drizzlepal.domains.medgo.shift.domain.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.medgo.shared.domain.model.enums.SlotPeriod;
import com.drizzlepal.domains.medgo.shift.domain.model.aggregate.DoctorShift;
import com.drizzlepal.domains.medgo.shift.domain.model.valueobject.DoctorShiftId;

public interface DoctorShiftRepository extends DomainRepository {

    DoctorShift save(DoctorShift shift);

    Optional<DoctorShift> findById(DoctorShiftId id);

    void deleteById(DoctorShiftId id);

    List<DoctorShift> findByDoctorIdAndDate(String doctorId, LocalDate date);

    boolean existsByDoctorIdAndDateAndPeriod(String doctorId, LocalDate date, SlotPeriod period);

    /** 原子占用一个号源：仅当排班开放且有余量时成功。 */
    boolean tryOccupy(String shiftId);

    /** 原子释放一个号源（不小于零）。 */
    void release(String shiftId);

    /** 按区间分页查询号源排班；dateFrom 与 dateTo 为空时忽略对应边界。 */
    PageResult<DoctorShift> page(String doctorId, String deptId, LocalDate dateFrom, LocalDate dateTo, int page,
            int size);

}