package com.petclinic.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.api.Result;
import com.petclinic.common.security.RequireRole;
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.pet.entity.Pet;
import com.petclinic.pet.mapper.PetMapper;
import com.petclinic.user.dto.AdminAnalyticsVO;
import com.petclinic.user.dto.AdminStatsVO;
import com.petclinic.user.dto.AdminUserVO;
import com.petclinic.user.entity.User;
import com.petclinic.user.mapper.AdminStatsMapper;
import com.petclinic.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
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
    private final UserMapper userMapper;
    private final PetMapper petMapper;

    /** 用户管理：主人账号分页（支持姓名/账号关键字），附带名下宠物列表 */
    @GetMapping("/users")
    public Result<IPage<AdminUserVO>> users(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String keyword) {

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(User::getRole, "OWNER")
                .and(StringUtils.hasText(keyword), w -> w
                        .like(User::getRealName, keyword)
                        .or().like(User::getUsername, keyword))
                .orderByDesc(User::getId);

        IPage<User> page = userMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);

        // 批量取这些主人名下的宠物，避免 N+1
        List<Long> ownerIds = page.getRecords().stream().map(User::getId).toList();
        Map<Long, List<Pet>> petsByOwner = ownerIds.isEmpty() ? Map.of()
                : petMapper.selectList(new LambdaQueryWrapper<Pet>()
                        .in(Pet::getOwnerId, ownerIds)
                        .orderByDesc(Pet::getId))
                .stream().collect(java.util.stream.Collectors.groupingBy(Pet::getOwnerId));

        IPage<AdminUserVO> voPage = page.convert(u -> {
            AdminUserVO vo = new AdminUserVO();
            vo.setId(u.getId());
            vo.setUsername(u.getUsername());
            vo.setRealName(u.getRealName());
            vo.setPhone(u.getPhone());
            vo.setStatus(u.getStatus());
            vo.setCreatedAt(u.getCreatedAt());
            List<AdminUserVO.PetBrief> pets = petsByOwner
                    .getOrDefault(u.getId(), Collections.emptyList())
                    .stream().map(p -> {
                        AdminUserVO.PetBrief b = new AdminUserVO.PetBrief();
                        b.setId(p.getId());
                        b.setName(p.getName());
                        b.setSpecies(p.getSpecies());
                        b.setGender(p.getGender());
                        return b;
                    }).toList();
            vo.setPets(pets);
            return vo;
        });
        return Result.ok(voPage);
    }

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

    /** 周期分析（图表数据）：range = day（今日）/ week（近 7 天）/ month（近 30 天） */
    @GetMapping("/analytics")
    public Result<AdminAnalyticsVO> analytics(@RequestParam(defaultValue = "week") String range) {
        AdminAnalyticsVO vo = new AdminAnalyticsVO();

        Map<String, Object> counts = adminStatsMapper.globalCounts();
        vo.setPetTotal(toLong(counts.get("petCount")));
        vo.setUserTotal(toLong(counts.get("userCount")));
        vo.setApptTotal(toLong(counts.get("appointmentCount")));
        vo.setPetToday(adminStatsMapper.petTodayCount());
        vo.setPetWeek(adminStatsMapper.petWeekCount());
        vo.setPetMonth(adminStatsMapper.petMonthCount());
        vo.setPetSpeciesDist(adminStatsMapper.petSpeciesDist());

        java.time.LocalDateTime since = "day".equalsIgnoreCase(range)
                ? java.time.LocalDate.now().atStartOfDay()
                : "month".equalsIgnoreCase(range)
                        ? java.time.LocalDate.now().minusDays(29).atStartOfDay()
                        : java.time.LocalDate.now().minusDays(6).atStartOfDay();

        vo.setRecordTypeDist(adminStatsMapper.recordTypeDistSince(since));

        // 医生接诊：接诊率 = 完成 /（预约数 - 已取消），保留 1 位小数
        List<Map<String, Object>> vets = new java.util.ArrayList<>();
        for (Map<String, Object> row : adminStatsMapper.vetConsultSince(since)) {
            long total = toLong(row.get("total"));
            long done = toLong(row.get("done"));
            long cancelled = toLong(row.get("cancelled"));
            long denom = total - cancelled;
            double rate = denom > 0 ? Math.round(done * 1000.0 / denom) / 10.0 : 0.0;
            Map<String, Object> item = new java.util.LinkedHashMap<>();
            item.put("name", row.get("name"));
            item.put("total", total);
            item.put("done", done);
            item.put("rate", rate);
            vets.add(item);
        }
        vo.setVetConsult(vets);

        return Result.ok(vo);
    }

    private long toLong(Object o) {
        if (o == null) {
            return 0L;
        }
        return ((Number) o).longValue();
    }
}
