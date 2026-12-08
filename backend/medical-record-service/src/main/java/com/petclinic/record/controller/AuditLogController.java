package com.petclinic.record.controller;

import com.petclinic.common.api.Result;
import com.petclinic.common.security.RequireRole;
import com.petclinic.record.entity.AuditLog;
import com.petclinic.record.mapper.AuditLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 审计日志查询接口（管理端）。
 *
 * <p>经网关后路径为 /api/record/audit-logs。返回全局审计日志（跨租户），
 * 仅管理员应能访问，后续可加 @PreAuthorize("hasRole('ADMIN')") 做鉴权。</p>
 */
@RestController
@RequestMapping("/audit-logs")
@RequiredArgsConstructor
@RequireRole("ADMIN")
public class AuditLogController {

    private final AuditLogMapper auditLogMapper;

    /** 查询最近 N 条全局审计日志 */
    @GetMapping
    public Result<List<AuditLog>> list(@RequestParam(defaultValue = "100") int limit) {
        return Result.ok(auditLogMapper.listGlobal(Math.min(limit, 500)));
    }
}
