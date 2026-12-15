package com.petclinic.user.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 周期分析数据（管理端图表，支持 日 / 周 / 月 三个周期）。
 */
@Data
public class AdminAnalyticsVO {

    /** 宠物总数 */
    private long petTotal;

    /** 注册用户总数 */
    private long userTotal;

    /** 预约（订单）总量 */
    private long apptTotal;

    /** 今日新增宠物数 */
    private long petToday;

    /** 近 7 天新增宠物数 */
    private long petWeek;

    /** 近 30 天新增宠物数 */
    private long petMonth;

    /** 宠物按物种分布：[{name, value}]（犬/猫/其他等） */
    private List<Map<String, Object>> petSpeciesDist;

    /** 周期内病历按科室分布：[{name, value}] */
    private List<Map<String, Object>> recordTypeDist;

    /** 周期内各医生接诊量与接诊率：[{name, total, done, rate}]，rate 为百分比（1 位小数） */
    private List<Map<String, Object>> vetConsult;
}
