package com.petclinic.record.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.record.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 审计日志 Mapper（只追加）。
 */
@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
}
