package com.petclinic.appointment.service;

import com.petclinic.appointment.dto.CreateScheduleRequest;
import com.petclinic.appointment.entity.Schedule;
import com.petclinic.appointment.mapper.ScheduleMapper;
import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.common.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;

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
}
