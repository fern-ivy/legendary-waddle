package com.petclinic.record.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.record.entity.FollowUpPlan;
import org.apache.ibatis.annotations.Mapper;

/**
 * 随访计划 Mapper。租户条件由拦截器自动追加。
 */
@Mapper
public interface FollowUpPlanMapper extends BaseMapper<FollowUpPlan> {
}
