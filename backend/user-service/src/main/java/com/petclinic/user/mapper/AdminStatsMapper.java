package com.petclinic.user.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 运营统计 Mapper。
 *
 * <p>管理端大屏需要跨租户的全局视图，故用 {@code @InterceptorIgnore(tenantLine = "true")}
 * 绕过 MyBatis-Plus 租户拦截器，直接对全库做聚合统计。所有库位于同一 MySQL 实例，
 * 跨库查询零额外成本。</p>
 */
@Mapper
public interface AdminStatsMapper {

    /** 各业务表记录总数（全局，跨库） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT " +
            "(SELECT COUNT(*) FROM petclinic_pet_db.pets) AS petCount, " +
            "(SELECT COUNT(*) FROM petclinic_vet_db.vets) AS vetCount, " +
            "(SELECT COUNT(*) FROM petclinic_user_db.users) AS userCount, " +
            "(SELECT COUNT(*) FROM petclinic_appointment_db.appointments) AS appointmentCount, " +
            "(SELECT COUNT(*) FROM petclinic_record_db.medical_records) AS recordCount, " +
            "(SELECT COUNT(*) FROM petclinic_record_db.follow_up_plans) AS followUpCount")
    Map<String, Object> globalCounts();

    /** 预约状态分布（全局） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT status AS name, COUNT(*) AS value " +
            "FROM petclinic_appointment_db.appointments " +
            "GROUP BY status ORDER BY value DESC")
    List<Map<String, Object>> appointmentStatusDist();

    /** 近 7 天预约量趋势（全局） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT DATE(created_at) AS day, COUNT(*) AS cnt " +
            "FROM petclinic_appointment_db.appointments " +
            "WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) " +
            "GROUP BY DATE(created_at) ORDER BY day")
    List<Map<String, Object>> appointmentTrend7d();

    /** 近 7 天新增宠物趋势（全局） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT DATE(created_at) AS day, COUNT(*) AS cnt " +
            "FROM petclinic_pet_db.pets " +
            "WHERE created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) " +
            "GROUP BY DATE(created_at) ORDER BY day")
    List<Map<String, Object>> petTrend7d();

    /** 医生列表（全局，管理端排班/团队视图） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT id, real_name, title, user_id FROM petclinic_vet_db.vets ORDER BY id")
    List<Map<String, Object>> allVets();

    /** 用户列表（全局，管理端租户/账号视图） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT id, username, real_name, role, status, tenant_id, created_at " +
            "FROM petclinic_user_db.users ORDER BY id")
    List<Map<String, Object>> allUsers();

    /** 租户内预约状态分布（当前租户） */
    @Select("SELECT status AS name, COUNT(*) AS value " +
            "FROM petclinic_appointment_db.appointments " +
            "WHERE tenant_id = #{tenantId} GROUP BY status ORDER BY value DESC")
    List<Map<String, Object>> appointmentStatusDistByTenant(@Param("tenantId") String tenantId);

    /** 租户内近 7 天预约趋势（当前租户） */
    @Select("SELECT DATE(created_at) AS day, COUNT(*) AS cnt " +
            "FROM petclinic_appointment_db.appointments " +
            "WHERE tenant_id = #{tenantId} AND created_at >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) " +
            "GROUP BY DATE(created_at) ORDER BY day")
    List<Map<String, Object>> appointmentTrend7dByTenant(@Param("tenantId") String tenantId);
}
