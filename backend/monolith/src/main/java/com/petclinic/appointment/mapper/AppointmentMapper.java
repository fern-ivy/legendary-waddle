package com.petclinic.appointment.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.appointment.entity.Appointment;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 预约单 Mapper。
 */
public interface AppointmentMapper extends BaseMapper<Appointment> {

    /**
     * 查询超时未支付的预约（跨租户，供定时任务扫描）。
     *
     * <p>{@code @InterceptorIgnore(tenantLine = "true")} 绕过租户行级拦截器，
     * 因为定时任务线程没有租户上下文，需要一次性扫出所有租户的超时单，
     * 再逐单根据其自带的 tenantId 重建上下文做释放。</p>
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM appt_appointments WHERE status = 'PENDING_PAY' AND created_at <= #{deadline}")
    List<Appointment> selectTimeoutPendingPay(@Param("deadline") LocalDateTime deadline);
}
