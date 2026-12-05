package com.petclinic.appointment.service;

import com.petclinic.appointment.dto.AppointmentVO;
import com.petclinic.appointment.entity.Appointment;
import com.petclinic.appointment.entity.Schedule;
import com.petclinic.appointment.mapper.AppointmentMapper;
import com.petclinic.appointment.mapper.ScheduleMapper;
import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.common.tenant.TenantContext;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 预约下单主流程 —— 防超卖三层防护的编排层。
 *
 * <p>流程（对齐落地方案 4.6）：</p>
 * <ol>
 *   <li>第 1 层：Redis Lua 原子扣减（{@link StockService#tryDeduct}）</li>
 *   <li>第 2 层：MySQL 乐观锁 CAS 兜底（{@link ScheduleMapper#deductWithOptimisticLock}）</li>
 *   <li>第 3 层：唯一索引 uk_pet_schedule 防重（重复预约抛 DuplicateKeyException）</li>
 * </ol>
 *
 * <p>DB 落库失败时回滚 Redis 库存，保证 Redis 与 DB 最终一致。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentMapper appointmentMapper;
    private final ScheduleMapper scheduleMapper;
    private final StockService stockService;
    private final AppointmentDelayPublisher delayPublisher;

    /**
     * 创建预约（下单）。
     *
     * @param scheduleId 号源 ID
     * @param petId      宠物 ID
     * @param vetId      医生 ID（冗余，便于查询）
     */
    @Transactional(rollbackFor = Exception.class)
    public Appointment createAppointment(Long scheduleId, Long petId, Long vetId) {
        String tenantId = TenantContext.tenantId();
        Long ownerId = TenantContext.userId();
        if (tenantId == null || ownerId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        // 第 1 层：Redis Lua 原子扣减
        stockService.tryDeduct(scheduleId, 1);

        // 第 2 层：MySQL remain_num > 0 原子 CAS 兜底（Redis 已串行化，这里只需防超卖）
        Schedule schedule = scheduleMapper.selectById(scheduleId);
        if (schedule == null || schedule.getStatus() == 0) {
            stockService.release(scheduleId, 1);
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        int updated = scheduleMapper.deductWithOptimisticLock(scheduleId);
        if (updated == 0) {
            // remain_num 已耗尽（理论上 Redis 已拦住，这里只是极端情况兜底）
            stockService.release(scheduleId, 1);
            throw new BizException(ErrorCode.SOLD_OUT);
        }

        // 第 3 层：唯一索引防重（同一宠物同一号源只能约一次）
        Appointment appointment = new Appointment();
        appointment.setAppointmentNo(generateAppointmentNo());
        appointment.setPetId(petId);
        appointment.setOwnerId(ownerId);
        appointment.setVetId(vetId);
        appointment.setScheduleId(scheduleId);
        appointment.setTenantId(tenantId);
        appointment.setStatus(Appointment.STATUS_PENDING_PAY);
        appointment.setCreatedAt(LocalDateTime.now());

        try {
            appointmentMapper.insert(appointment);
        } catch (DuplicateKeyException e) {
            // 重复预约：回滚库存 + 乐观锁已扣的 remain_num 也需回补
            stockService.release(scheduleId, 1);
            scheduleMapper.releaseStock(scheduleId);
            throw new BizException(ErrorCode.DUPLICATE_APPOINTMENT);
        }

        // 延迟队列：15 分钟未支付自动释放（消息携带 tenantId，供消费者重建上下文）
        delayPublisher.publishDelayedCancel(appointment.getId(), tenantId);

        return appointment;
    }

    /**
     * 用户主动取消预约。
     *
     * <p>仅「待支付」状态可取消；取消后释放号源（DB remain_num + Redis 库存）。
     * 幂等：已取消/已支付等状态直接返回业务错误，重复取消不产生副作用。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public Appointment cancelAppointment(Long appointmentId) {
        Long ownerId = TenantContext.userId();
        if (ownerId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        Appointment appointment = appointmentMapper.selectById(appointmentId);
        if (appointment == null) {
            throw new BizException(ErrorCode.APPOINTMENT_NOT_FOUND);
        }
        // 归属校验：只能取消自己的预约
        if (!ownerId.equals(appointment.getOwnerId())) {
            throw new BizException(ErrorCode.FORBIDDEN);
        }
        // 状态校验：仅待支付可取消
        if (Appointment.STATUS_CANCELLED.equals(appointment.getStatus())) {
            throw new BizException(ErrorCode.ALREADY_CANCELLED);
        }
        if (!Appointment.STATUS_PENDING_PAY.equals(appointment.getStatus())) {
            throw new BizException(ErrorCode.CANCEL_NOT_ALLOWED);
        }

        // 置为取消
        Appointment update = new Appointment();
        update.setId(appointmentId);
        update.setStatus(Appointment.STATUS_CANCELLED);
        appointmentMapper.updateById(update);

        // 释放号源：DB + Redis（releaseStock/release 均幂等，防止与延迟消费者重复释放）
        scheduleMapper.releaseStock(appointment.getScheduleId());
        stockService.release(appointment.getScheduleId(), 1);

        log.info("用户主动取消预约 appointmentId={} scheduleId={}", appointmentId, appointment.getScheduleId());
        appointment.setStatus(Appointment.STATUS_CANCELLED);
        return appointment;
    }

    private String generateAppointmentNo() {
        return "AP" + System.currentTimeMillis()
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    /**
     * 分页查询当前用户的预约单（按创建时间倒序）。
     */
    public IPage<AppointmentVO> pageMine(long pageNum, long pageSize) {
        Long ownerId = TenantContext.userId();
        if (ownerId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }

        Page<Appointment> page = appointmentMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<Appointment>()
                        .eq(Appointment::getOwnerId, ownerId)
                        .orderByDesc(Appointment::getCreatedAt));

        List<AppointmentVO> records = page.getRecords().stream()
                .map(a -> {
                    AppointmentVO vo = AppointmentVO.from(a);
                    // 关联号源时段
                    Schedule schedule = scheduleMapper.selectById(a.getScheduleId());
                    if (schedule != null) {
                        vo.setScheduleStart(schedule.getStartTime());
                        vo.setScheduleEnd(schedule.getEndTime());
                    }
                    return vo;
                })
                .toList();

        Page<AppointmentVO> voPage = new Page<>(pageNum, pageSize, page.getTotal());
        voPage.setRecords(records);
        return voPage;
    }
}
