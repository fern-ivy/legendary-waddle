package com.petclinic.appointment;

import com.petclinic.appointment.dto.CreateScheduleRequest;
import com.petclinic.appointment.entity.Appointment;
import com.petclinic.appointment.entity.Schedule;
import com.petclinic.appointment.mapper.AppointmentMapper;
import com.petclinic.appointment.mapper.ScheduleMapper;
import com.petclinic.appointment.service.AppointmentService;
import com.petclinic.appointment.service.ScheduleService;
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.common.tenant.TenantUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 延迟队列闭环验证：下单未支付 → 超时自动释放号源。
 *
 * <p>通过测试配置把支付超时缩短到 3 秒，快速验证「延迟消息 → 消费者 → 释放号源」链路。</p>
 */
@SpringBootTest
@TestPropertySource(properties = {
        "petclinic.appointment.pay-timeout-minutes=0.05" // 0.05 分钟 = 3 秒，快速验证延迟释放
})
class DelayedReleaseTest {

    @Autowired
    private ScheduleService scheduleService;

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private ScheduleMapper scheduleMapper;

    @Autowired
    private AppointmentMapper appointmentMapper;

    @Test
    void unpaidAppointment_shouldReleaseStockAfterDelay() throws InterruptedException {
        TenantContext.set(new TenantUser(1L, "t001", Set.of("OWNER")));

        // 1. 创建一个只有 1 个号的排班
        CreateScheduleRequest req = new CreateScheduleRequest();
        req.setVetId(888L);
        req.setStartTime(LocalDateTime.now().plusDays(2));
        req.setEndTime(LocalDateTime.now().plusDays(2).plusHours(3));
        req.setTotalNum(1);
        Schedule schedule = scheduleService.createSchedule(req);
        Long scheduleId = schedule.getId();
        assertEquals(1, schedule.getRemainNum());

        // 2. 下单（号源扣减到 0）
        Appointment appointment = appointmentService.createAppointment(scheduleId, 1001L, 888L);
        assertEquals(0, scheduleMapper.selectById(scheduleId).getRemainNum());

        // 3. 等待延迟消息触发（0.05 分钟 = 3 秒），留足余量等 8 秒
        Thread.sleep(8000);

        // 4. 断言号源被释放回 1，预约单状态变为 CANCELLED
        Schedule after = scheduleMapper.selectById(scheduleId);
        Appointment cancelCheck = appointmentMapper.selectById(appointment.getId());
        System.out.printf("[延迟释放] 号源释放后 remain=%d 预约状态=%s%n",
                after.getRemainNum(), cancelCheck.getStatus());
        assertEquals(1, after.getRemainNum(), "未支付号源应在超时后自动释放");
        assertEquals(Appointment.STATUS_CANCELLED, cancelCheck.getStatus());

        TenantContext.clear();
    }
}
