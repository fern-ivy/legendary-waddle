package com.petclinic.appointment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 排班号源实体（防超卖核心表）。
 *
 * <p>{@code @Version} 配合乐观锁拦截器，是 MySQL 层的兜底 CAS。</p>
 */
@Data
@TableName("appt_schedule")
public class Schedule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long vetId;

    private String tenantId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer totalNum;

    private Integer remainNum;

    /** 乐观锁版本号 */
    @Version
    private Integer version;

    private Integer status;

    private LocalDateTime createdAt;
}
