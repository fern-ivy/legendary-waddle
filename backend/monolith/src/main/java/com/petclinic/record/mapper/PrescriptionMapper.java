package com.petclinic.record.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.record.entity.Prescription;
import org.apache.ibatis.annotations.Mapper;

/**
 * 处方明细 Mapper。
 */
@Mapper
public interface PrescriptionMapper extends BaseMapper<Prescription> {
}
