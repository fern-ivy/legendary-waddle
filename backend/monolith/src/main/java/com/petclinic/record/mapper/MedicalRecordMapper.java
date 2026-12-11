package com.petclinic.record.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.record.entity.MedicalRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 病历 Mapper。继承 BaseMapper 获得通用 CRUD，租户条件由拦截器自动追加。
 */
@Mapper
public interface MedicalRecordMapper extends BaseMapper<MedicalRecord> {
}
