package com.petclinic.record.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.record.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 审计日志 Mapper（只追加）。
 */
@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {

    /** 全局审计日志（管理端，跨租户，绕过租户拦截器） */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM record_audit_log ORDER BY id DESC LIMIT #{limit}")
    List<AuditLog> listGlobal(@Param("limit") int limit);
}
