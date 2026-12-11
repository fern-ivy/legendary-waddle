package com.petclinic.appointment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.appointment.entity.Appointment;
import com.petclinic.appointment.entity.Schedule;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 排班号源 Mapper。
 */
public interface ScheduleMapper extends BaseMapper<Schedule> {

    /**
     * 扣减号源（MySQL 层兜底 CAS）。
     *
     * <p>只保留 {@code remain_num > 0} 条件——这条 UPDATE 本身就是一次原子 CAS，
     * 即使并发执行也只有一个请求能把 remain_num 扣到 0，天然不会超卖。</p>
     *
     * <p>为什么不加 version 乐观锁：Redis Lua 已在前置层串行化放行（最多 total_num
     * 个请求进入 DB），MySQL 层的职责只是「兜底防超卖」而非「再次竞争」。
     * 若再加 version 条件，高并发下 version 大面积冲突，失败请求会被误判为「约满」，
     * 导致明明有号却卖不出去（压测中 100 抢 50 只卖出 6 个的真实 bug）。</p>
     *
     * @return 影响行数，0 表示号源已耗尽
     */
    @Update("UPDATE appt_schedule SET remain_num = remain_num - 1, version = version + 1 " +
            "WHERE id = #{scheduleId} AND remain_num > 0")
    int deductWithOptimisticLock(@Param("scheduleId") Long scheduleId);

    /**
     * 释放号源（取消/超时回滚）。
     */
    @Update("UPDATE appt_schedule SET remain_num = remain_num + 1, version = version + 1 " +
            "WHERE id = #{scheduleId} AND remain_num < total_num")
    int releaseStock(@Param("scheduleId") Long scheduleId);
}
