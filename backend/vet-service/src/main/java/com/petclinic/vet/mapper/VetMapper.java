package com.petclinic.vet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.vet.entity.Vet;
import org.apache.ibatis.annotations.Mapper;

/**
 * 医生 Mapper。继承 BaseMapper 获得通用 CRUD，租户条件由拦截器自动追加。
 */
@Mapper
public interface VetMapper extends BaseMapper<Vet> {
}
