package com.petclinic.appointment;

import com.petclinic.appointment.dto.CreateScheduleRequest;
import com.petclinic.appointment.entity.Schedule;
import com.petclinic.appointment.mapper.ScheduleMapper;
import com.petclinic.appointment.service.AppointmentService;
import com.petclinic.appointment.service.ScheduleService;
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.common.tenant.TenantUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 防超卖并发压测：100 线程抢 50 个号，验证零超卖。
 *
 * <p>对账公式：成功预约数 + 剩余号源 == 总号源（50）。</p>
 *
 * <p>依赖真实环境（MySQL + Redis），需先启动中间件与依赖库。
 * 运行：mvn -pl appointment-service test -Dtest=AntiOversellConcurrencyTest</p>
 */
@SpringBootTest
class AntiOversellConcurrencyTest {

    private static final int TOTAL = 50;
    private static final int THREADS = 100;

    @Autowired
    private ScheduleService scheduleService;

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private ScheduleMapper scheduleMapper;

    @Test
    void concurrentBooking_shouldNotOversell() throws InterruptedException {
        // 主线程也需建立租户上下文（创建排班时用）
        TenantContext.set(new TenantUser(1L, "t001", Set.of("OWNER")));

        // 1. 准备：创建一个 50 个号的排班（自动预热 Redis 库存）
        CreateScheduleRequest req = new CreateScheduleRequest();
        req.setVetId(999L);
        req.setStartTime(LocalDateTime.now().plusDays(1));
        req.setEndTime(LocalDateTime.now().plusDays(1).plusHours(3));
        req.setTotalNum(TOTAL);
        Schedule schedule = scheduleService.createSchedule(req);
        Long scheduleId = schedule.getId();

        // 2. 100 线程并发抢号
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);
        AtomicInteger success = new AtomicInteger(0);
        AtomicInteger fail = new AtomicInteger(0);
        ConcurrentHashMap<String, AtomicInteger> failReasons = new ConcurrentHashMap<>();

        for (int i = 0; i < THREADS; i++) {
            final long petId = i + 1; // 每只宠物唯一，绕开唯一索引，只测号源维度
            pool.submit(() -> {
                // 手动建立租户上下文（不走 HTTP，无拦截器）
                TenantContext.set(new TenantUser(1L, "t001", Set.of("OWNER")));
                ready.countDown();
                try {
                    start.await();
                    appointmentService.createAppointment(scheduleId, petId, 999L);
                    success.incrementAndGet();
                } catch (Exception e) {
                    // 号源已满/乐观锁冲突都算失败，符合预期
                    fail.incrementAndGet();
                    String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    failReasons.computeIfAbsent(reason, k -> new AtomicInteger()).incrementAndGet();
                } finally {
                    TenantContext.clear();
                    done.countDown();
                }
            });
        }

        ready.await();
        start.countDown(); // 同时放行，制造最大并发
        done.await();
        pool.shutdown();

        // 3. 对账：成功数 + 剩余数 == 总数
        Schedule after = scheduleMapper.selectById(scheduleId);
        int sold = success.get();
        int remain = after.getRemainNum();
        int version = after.getVersion();

        System.out.printf("[对账] 并发线程=%d 成功预约=%d 失败=%d DB剩余=%d 版本号=%d%n",
                THREADS, sold, fail.get(), remain, version);
        System.out.println("[失败原因分布] " + failReasons);

        // 零超卖断言：卖出 + 剩余 必须等于总数；且剩余不可能是负数
        assertEquals(TOTAL, sold + remain, "号源必须零超卖");
        assertTrue(remain >= 0, "剩余号源不能为负");
        assertEquals(TOTAL, sold + remain, "乐观锁版本号应等于卖出数");
        assertEquals(sold, version, "乐观锁版本号应等于成功卖出数");
    }
}
