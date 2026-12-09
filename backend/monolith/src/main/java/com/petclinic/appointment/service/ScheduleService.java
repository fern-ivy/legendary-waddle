package com.petclinic.appointment.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.appointment.dto.CreateScheduleRequest;
import com.petclinic.appointment.dto.ScheduleVO;
import com.petclinic.appointment.entity.Schedule;
import com.petclinic.appointment.mapper.ScheduleMapper;
import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.common.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 排班号源服务：创建排班并预热 Redis 库存。
 *
 * <p>生产环境中排班通常由医生端/管理端生成，这里提供一个最小入口，
 * 便于压测前造号源数据、演示防超卖链路。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final ScheduleMapper scheduleMapper;
    private final StockService stockService;
    private final StringRedisTemplate redisTemplate;

    @Transactional(rollbackFor = Exception.class)
    public Schedule createSchedule(CreateScheduleRequest request) {
        String tenantId = TenantContext.tenantId();
        if (!StringUtils.hasText(tenantId)) {
            throw new BizException(ErrorCode.TENANT_MISSING);
        }

        Schedule schedule = new Schedule();
        schedule.setVetId(request.getVetId());
        schedule.setTenantId(tenantId);
        schedule.setStartTime(request.getStartTime());
        schedule.setEndTime(request.getEndTime());
        schedule.setTotalNum(request.getTotalNum());
        schedule.setRemainNum(request.getTotalNum());
        schedule.setVersion(0);
        schedule.setStatus(1);
        schedule.setCreatedAt(LocalDateTime.now());

        scheduleMapper.insert(schedule);

        // 预热 Redis 库存：TTL 设为排班结束时间 + 1 天
        Duration ttl = Duration.between(LocalDateTime.now(), request.getEndTime()).plusDays(1);
        stockService.warmUp(schedule.getId(), request.getTotalNum(), ttl);

        log.info("排班创建并预热 scheduleId={} total={}", schedule.getId(), request.getTotalNum());
        return schedule;
    }

    /**
     * 分页查询可预约号源（预约大厅）。
     *
     * <p>只返回 {@code status=1} 且 {@code end_time > now} 的号源，
     * 剩余量优先取 Redis 实时库存（防超卖以 Redis 为准）。</p>
     */
    public IPage<ScheduleVO> pageAvailable(long pageNum, long pageSize) {
        LocalDateTime now = LocalDateTime.now();
        Page<Schedule> page = scheduleMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Schedule>()
                        .eq(Schedule::getStatus, 1)
                        .gt(Schedule::getEndTime, now)
                        .orderByAsc(Schedule::getStartTime));

        List<ScheduleVO> records = page.getRecords().stream()
                .map(s -> {
                    String redisRemain = redisTemplate.opsForValue().get("stock:schedule:" + s.getId());
                    Integer remain = null;
                    if (StringUtils.hasText(redisRemain)) {
                        try {
                            remain = Integer.parseInt(redisRemain);
                        } catch (NumberFormatException ignored) {
                            // 回退到 DB
                        }
                    }
                    return ScheduleVO.from(s, remain);
                })
                .toList();

        Page<ScheduleVO> voPage = new Page<>(pageNum, pageSize, page.getTotal());
        voPage.setRecords(records);
        return voPage;
    }
}
