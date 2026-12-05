package com.petclinic.appointment.dto;

import com.petclinic.appointment.entity.Schedule;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 号源视图对象（前端预约大厅展示）。
 *
 * <p>{@code remainNum} 优先取 Redis 实时库存（防超卖以 Redis 为准），
 * Redis 未命中时回退到 DB 的 remain_num。</p>
 */
@Data
public class ScheduleVO {

    private Long id;
    private Long vetId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer totalNum;
    private Integer remainNum;
    private Integer status;

    public static ScheduleVO from(Schedule schedule, Integer remainNum) {
        ScheduleVO vo = new ScheduleVO();
        vo.setId(schedule.getId());
        vo.setVetId(schedule.getVetId());
        vo.setStartTime(schedule.getStartTime());
        vo.setEndTime(schedule.getEndTime());
        vo.setTotalNum(schedule.getTotalNum());
        vo.setRemainNum(remainNum != null ? remainNum : schedule.getRemainNum());
        vo.setStatus(schedule.getStatus());
        return vo;
    }
}
