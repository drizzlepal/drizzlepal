package com.drizzlepal.domains.medgo.staffing.application;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.medgo.staffing.application.result.DepartmentResult;
import com.drizzlepal.domains.medgo.staffing.application.result.DoctorResult;
import com.drizzlepal.domains.medgo.staffing.domain.model.enums.DoctorTitle;

/** 科室与医生查询服务（小程序端展示）。 */
public interface StaffingQueryService {

    /** 分页查询科室列表。 */
    PageResult<DepartmentResult> listDepartments(int page, int size);

    /**
     * 分页查询医生列表。
     *
     * @param deptId
     *        科室标识（可为空）
     * @param keyword
     *        姓名/职称关键字（可为空）
     * @param title
     *        职称筛选（可为空）
     * @param page
     *        页码
     * @param size
     *        每页大小
     */
    PageResult<DoctorResult> listDoctors(String deptId, String keyword, DoctorTitle title, int page, int size);

    /** 查询医生详情。 */
    DoctorResult getDoctor(String doctorId);

    /**
     * 按科室标识查询科室名称。
     *
     * @param deptId
     *        科室标识
     * @return 科室名称，不存在返回 {@link Optional#empty()}
     */
    Optional<String> getDepartmentName(String deptId);

}