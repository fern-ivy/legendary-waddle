package com.petclinic.record.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.record.entity.LabReport;
import org.apache.ibatis.annotations.Mapper;

/**
 * 检验报告 Mapper。
 */
@Mapper
public interface LabReportMapper extends BaseMapper<LabReport> {
}
