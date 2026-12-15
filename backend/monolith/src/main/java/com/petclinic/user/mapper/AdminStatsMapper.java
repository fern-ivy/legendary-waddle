package com.petclinic.user.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 运营统计 Mapper。
 *
 * <p>管理端大屏需要跨租户的全局视图，故用 {@code @InterceptorIgnore(tenantLine = "true")}
 * 绕过 MyBatis-Plus 租户拦截器，直接对全库做聚合统计。单体架构下所有表位于同一
 * {@code petclinic_db} 库，按模块前缀区分，无跨库查询。</p>
 */
@Mapper
public interface AdminStatsMapper {

    /** 各业务表记录总数（全局） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT " +
            "(SELECT COUNT(*) FROM pet_pets) AS petCount, " +
            "(SELECT COUNT(*) FROM vet_vets) AS vetCount, " +
            "(SELECT COUNT(*) FROM user_users) AS userCount, " +
            "(SELECT COUNT(*) FROM appt_appointments) AS appointmentCount, " +
            "(SELECT COUNT(*) FROM record_medical_records) AS recordCount, " +
            "(SELECT COUNT(*) FROM record_follow_up_plans) AS followUpCount")
    Map<String, Object> globalCounts();

    /** 预约状态分布（全局） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT status AS name, COUNT(*) AS value " +
            "FROM appt_appointments " +
            "GROUP BY status ORDER BY value DESC")
    List<Map<String, Object>> appointmentStatusDist();

    /** 近 7 天预约量趋势（全局） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT DATE(created_at) AS day, COUNT(*) AS cnt " +
            "FROM appt_appointments " +
            "WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) " +
            "GROUP BY DATE(created_at) ORDER BY day")
    List<Map<String, Object>> appointmentTrend7d();

    /** 近 7 天新增宠物趋势（全局） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT DATE(created_at) AS day, COUNT(*) AS cnt " +
            "FROM pet_pets " +
            "WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) " +
            "GROUP BY DATE(created_at) ORDER BY day")
    List<Map<String, Object>> petTrend7d();

    /** 医生列表（全局，管理端排班/团队视图） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT id, real_name, title, user_id FROM vet_vets ORDER BY id")
    List<Map<String, Object>> allVets();

    /** 用户列表（全局，管理端租户/账号视图） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT id, username, real_name, role, status, tenant_id, created_at " +
            "FROM user_users ORDER BY id")
    List<Map<String, Object>> allUsers();

    /** 租户内预约状态分布（当前租户） */
    @Select("SELECT status AS name, COUNT(*) AS value " +
            "FROM appt_appointments " +
            "WHERE tenant_id = #{tenantId} GROUP BY status ORDER BY value DESC")
    List<Map<String, Object>> appointmentStatusDistByTenant(@Param("tenantId") String tenantId);

    /** 租户内近 7 天预约趋势（当前租户） */
    @Select("SELECT DATE(created_at) AS day, COUNT(*) AS cnt " +
            "FROM appt_appointments " +
            "WHERE tenant_id = #{tenantId} AND created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) " +
            "GROUP BY DATE(created_at) ORDER BY day")
    List<Map<String, Object>> appointmentTrend7dByTenant(@Param("tenantId") String tenantId);

    /* ----------------------- 周期分析（图表，全局） ----------------------- */

    /** 今日新增宠物数（全局） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT COUNT(*) FROM pet_pets WHERE created_at >= CURDATE()")
    long petTodayCount();

    /** 近 7 天新增宠物数（全局） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT COUNT(*) FROM pet_pets WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY)")
    long petWeekCount();

    /** 近 30 天新增宠物数（全局） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT COUNT(*) FROM pet_pets WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 29 DAY)")
    long petMonthCount();

    /** 宠物按物种分布（全局，species：犬/猫/其他等） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT COALESCE(NULLIF(species, ''), '其他') AS name, COUNT(*) AS value " +
            "FROM pet_pets GROUP BY COALESCE(NULLIF(species, ''), '其他') ORDER BY value DESC")
    List<Map<String, Object>> petSpeciesDist();

    /** 周期内病历按科室分布（全局，诊断内容已加密，以接诊医生科室作为类型维度） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT COALESCE(NULLIF(v.department, ''), '未分配') AS name, COUNT(*) AS value " +
            "FROM record_medical_records r LEFT JOIN vet_vets v ON v.id = r.vet_id " +
            "WHERE r.created_at >= #{since} " +
            "GROUP BY name ORDER BY value DESC")
    List<Map<String, Object>> recordTypeDistSince(@Param("since") LocalDateTime since);

    /** 周期内各医生预约量与完成量（全局，deleted=0 的在职医生） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT v.real_name AS name, COUNT(*) AS total, " +
            "COALESCE(SUM(a.status = 'DONE'), 0) AS done, " +
            "COALESCE(SUM(a.status = 'CANCELLED'), 0) AS cancelled " +
            "FROM appt_appointments a JOIN vet_vets v ON v.id = a.vet_id AND v.deleted = 0 " +
            "WHERE a.created_at >= #{since} " +
            "GROUP BY v.id, v.real_name ORDER BY total DESC")
    List<Map<String, Object>> vetConsultSince(@Param("since") LocalDateTime since);
}
