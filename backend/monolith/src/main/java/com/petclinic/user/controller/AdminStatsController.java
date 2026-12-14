package com.petclinic.user.controller;

import com.petclinic.common.api.Result;
import com.petclinic.common.security.RequireRole;
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.user.dto.AdminStatsVO;
import com.petclinic.user.mapper.AdminStatsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 运营统计接口（管理端大屏）。
 *
 * <p>经网关后路径为 /api/user/admin/stats。管理员角色可访问全局视图，
 * 普通用户仅能看到当前租户的数据（后续可加 @PreAuthorize 做更细粒度控制）。</p>
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@RequireRole(any = {"ADMIN", "HOSPITAL"})
public class AdminStatsController {

    private final AdminStatsMapper adminStatsMapper;

    /** 运营统计总览（大屏核心数据） */
    @GetMapping("/stats")
    public Result<AdminStatsVO> stats() {
        AdminStatsVO vo = new AdminStatsVO();

        // 全局计数（跨租户）
        Map<String, Object> counts = adminStatsMapper.globalCounts();
        vo.setPetCount(toLong(counts.get("petCount")));
        vo.setVetCount(toLong(counts.get("vetCount")));
        vo.setUserCount(toLong(counts.get("userCount")));
        vo.setAppointmentCount(toLong(counts.get("appointmentCount")));
        vo.setRecordCount(toLong(counts.get("recordCount")));
        vo.setFollowUpCount(toLong(counts.get("followUpCount")));

        // 预约状态分布 & 趋势
        vo.setAppointmentStatus(adminStatsMapper.appointmentStatusDist());
        vo.setAppointmentTrend(adminStatsMapper.appointmentTrend7d());
        vo.setPetTrend(adminStatsMapper.petTrend7d());

        // 医生 & 用户列表
        vo.setVets(adminStatsMapper.allVets());
        vo.setUsers(adminStatsMapper.allUsers());

        vo.setGlobal(true);
        return Result.ok(vo);
    }

    /** 当前租户的运营统计（普通门店视角） */
    @GetMapping("/stats/tenant")
    public Result<AdminStatsVO> tenantStats() {
        String tenantId = TenantContext.tenantId();
        AdminStatsVO vo = new AdminStatsVO();

        // 全局计数仍返回（用于对比），但趋势/分布返回本租户
        Map<String, Object> counts = adminStatsMapper.globalCounts();
        vo.setPetCount(toLong(counts.get("petCount")));
        vo.setVetCount(toLong(counts.get("vetCount")));
        vo.setUserCount(toLong(counts.get("userCount")));
        vo.setAppointmentCount(toLong(counts.get("appointmentCount")));
        vo.setRecordCount(toLong(counts.get("recordCount")));
        vo.setFollowUpCount(toLong(counts.get("followUpCount")));

        if (tenantId != null) {
            vo.setAppointmentStatus(adminStatsMapper.appointmentStatusDistByTenant(tenantId));
            vo.setAppointmentTrend(adminStatsMapper.appointmentTrend7dByTenant(tenantId));
        } else {
            vo.setAppointmentStatus(List.of());
            vo.setAppointmentTrend(List.of());
        }
        vo.setPetTrend(adminStatsMapper.petTrend7d());
        vo.setVets(adminStatsMapper.allVets());
        vo.setUsers(adminStatsMapper.allUsers());

        vo.setGlobal(false);
        return Result.ok(vo);
    }

    private long toLong(Object o) {
        if (o == null) {
            return 0L;
        }
        return ((Number) o).longValue();
    }
}
