package com.petclinic.appointment.mq;

import com.petclinic.appointment.entity.Appointment;
import com.petclinic.appointment.mapper.AppointmentMapper;
import com.petclinic.appointment.mapper.ScheduleMapper;
import com.petclinic.appointment.service.StockService;
import com.petclinic.appointment.entity.Schedule;
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.common.tenant.TenantUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 延迟取消消费者：15 分钟后检查支付状态，未支付则释放号源。
 *
 * <p><b>幂等保证</b>：消费时再查一次 DB 状态，若已是 PAID/CANCELLED 直接 ack，
 * 重复投递不产生副作用。</p>
 *
 * <p><b>租户上下文</b>：MQ 消费者不在 HTTP 链路，ThreadLocal 不会自动带过来，
 * 必须从消息体取 tenantId 重建 {@code TenantContext}，否则租户拦截器查不到数据。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AppointmentCancelConsumer {

    private final AppointmentMapper appointmentMapper;
    private final ScheduleMapper scheduleMapper;
    private final StockService stockService;

    @RabbitListener(queues = MqConstants.DELAYED_CANCEL_QUEUE)
    public void onDelayedCancel(DelayedCancelMessage message) {
        Long appointmentId = message.getAppointmentId();
        String tenantId = message.getTenantId();

        // 重建租户上下文（MQ 线程无 HTTP 拦截器，需手动 set）
        TenantContext.set(new TenantUser(null, tenantId, Set.of()));
        try {
            Appointment appointment = appointmentMapper.selectById(appointmentId);
            if (appointment == null) {
                return;
            }

            // 幂等：已支付或已取消，直接结束
            if (Appointment.STATUS_PAID.equals(appointment.getStatus())
                    || Appointment.STATUS_CANCELLED.equals(appointment.getStatus())) {
                return;
            }

            // 未支付：置为取消 + 释放号源（DB remain_num + Redis 库存）
            Appointment update = new Appointment();
            update.setId(appointmentId);
            update.setStatus(Appointment.STATUS_CANCELLED);
            appointmentMapper.updateById(update);

            scheduleMapper.releaseStock(appointment.getScheduleId());
            stockService.release(appointment.getScheduleId(), 1);

            log.info("预约超时释放 appointmentId={} scheduleId={}", appointmentId, appointment.getScheduleId());
        } finally {
            TenantContext.clear();
        }
    }
}
