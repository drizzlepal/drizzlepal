package com.drizzlepal.domains.medgo.staffing.infrastructure.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.infrastructure.controller.InfrastructureController;
import com.drizzlepal.domains.medgo.staffing.infrastructure.assembler.DepartmentInfraAssembler;
import com.drizzlepal.domains.medgo.staffing.infrastructure.controller.response.DepartmentInfraResult;
import com.drizzlepal.domains.medgo.staffing.application.service.StaffingQueryAppService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "科室查询（小程序）")
@RestController
@RequestMapping("/api/medgo/departments")
public class DepartmentInfraController implements InfrastructureController {

    private final StaffingQueryAppService staffingQueryService;

    private final DepartmentInfraAssembler departmentAssembler;

    /**
     * 构造科室查询控制器。
     *
     * @param staffingQueryService
     *        科室与医生查询服务
     */
    public DepartmentInfraController(StaffingQueryAppService staffingQueryService,
            DepartmentInfraAssembler departmentAssembler) {
        this.staffingQueryService = staffingQueryService;
        this.departmentAssembler = departmentAssembler;
    }

    /**
     * 查询全科室列表（小程序端，一次取全量）。
     *
     * @return 科室响应列表
     */
    @Operation(summary = "查询全科室列表")
    @AuditLog(module = "medgo-staffing-department", action = "listAll", targetType = "department")
    @GetMapping
    public ResponseEntity<List<DepartmentInfraResult>> listAll() {
        LogUtils.interfaceLog("接口调用 GET /api/medgo/departments listAll");
        List<DepartmentInfraResult> responses = staffingQueryService.listDepartments(1, 500).getRecords().stream()
                .map(departmentAssembler::toResponse).toList();
        return ResponseEntity.ok(responses);
    }

}