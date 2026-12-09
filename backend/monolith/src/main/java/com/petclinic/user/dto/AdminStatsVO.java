package com.petclinic.user.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 运营统计视图对象（管理端大屏）。
 */
@Data
public class AdminStatsVO {

    /** 宠物总数 */
    private long petCount;
    /** 医生总数 */
    private long vetCount;
    /** 用户总数 */
    private long userCount;
    /** 预约总数 */
    private long appointmentCount;
    /** 病历总数 */
    private long recordCount;
    /** 随访计划总数 */
    private long followUpCount;

    /** 预约状态分布：[{name, value}] */
    private List<Map<String, Object>> appointmentStatus;
    /** 近 7 天预约趋势：[{day, cnt}] */
    private List<Map<String, Object>> appointmentTrend;
    /** 近 7 天新增宠物趋势：[{day, cnt}] */
    private List<Map<String, Object>> petTrend;

    /** 医生列表（全局）：[{id, realName, title}] */
    private List<Map<String, Object>> vets;
    /** 用户列表（全局）：[{id, username, realName, role, status, tenantId}] */
    private List<Map<String, Object>> users;

    /** 是否为平台管理员视图（true 表示全局，false 表示当前租户） */
    private boolean global;
}
