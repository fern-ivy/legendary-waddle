package com.petclinic.appointment.service;

import com.petclinic.appointment.entity.Appointment;
import com.petclinic.appointment.mapper.AppointmentMapper;
import com.petclinic.appointment.mapper.ScheduleMapper;
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.common.tenant.TenantUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 预约超时未支付释放扫描器。
 *
 * <p>替代原 RabbitMQ 延迟队列：每隔一段固定间隔扫描「待支付且超过 N 分钟」的预约，
 * 自动取消并释放号源。单体架构下去掉 RabbitMQ 依赖，降低部署成本。</p>
 *
 * <p><b>租户上下文</b>：定时任务线程不在 HTTP 链路，ThreadLocal 无租户信息，
 * 因此查询用 {@code @InterceptorIgnore} 跨租户扫出超时单，再逐单按其自带
 * tenantId 重建 {@code TenantContext} 后做释放，保证租户拦截器能定位到数据。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentTimeoutScanner {

    private final AppointmentMapper appointmentMapper;
    private final ScheduleMapper scheduleMapper;
    private final StockService stockService;

    @Value("${petclinic.appointment.pay-timeout-minutes:15}")
    private long payTimeoutMinutes;

    /**
     * 每分钟扫描一次超时未支付预约并释放号源。
     */
    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void scanAndReleaseTimeout() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(payTimeoutMinutes);
        List<Appointment> timeoutList = appointmentMapper.selectTimeoutPendingPay(deadline);
        if (timeoutList.isEmpty()) {
            return;
        }

        for (Appointment appointment : timeoutList) {
            Long appointmentId = appointment.getId();
            String tenantId = appointment.getTenantId();
            try {
                // 重建租户上下文，供后续 DB 操作与库存释放使用
                TenantContext.set(new TenantUser(null, tenantId, Set.of()));

                // 幂等：处理前再查一次，已支付/已取消则跳过
                Appointment latest = appointmentMapper.selectById(appointmentId);
                if (latest == null
                        || Appointment.STATUS_PAID.equals(latest.getStatus())
                        || Appointment.STATUS_CANCELLED.equals(latest.getStatus())) {
                    continue;
                }

                // 置为取消，并释放防重键（active_key 置 NULL，允许同宠物同号源重新预约）
                appointmentMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Appointment>()
                        .eq(Appointment::getId, appointmentId)
                        .set(Appointment::getStatus, Appointment.STATUS_CANCELLED)
                        .set(Appointment::getActiveKey, null));

                scheduleMapper.releaseStock(latest.getScheduleId());
                stockService.release(latest.getScheduleId(), 1);

                log.info("预约超时释放 appointmentId={} scheduleId={} tenantId={}",
                        appointmentId, latest.getScheduleId(), tenantId);
            } catch (Exception e) {
                log.error("预约超时释放失败 appointmentId={}", appointmentId, e);
            } finally {
                TenantContext.clear();
            }
        }
    }
}
