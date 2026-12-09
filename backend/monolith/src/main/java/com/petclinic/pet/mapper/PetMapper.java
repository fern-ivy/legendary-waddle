package com.petclinic.pet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.pet.entity.Pet;
import org.apache.ibatis.annotations.Mapper;

/**
 * 宠物 Mapper。继承 BaseMapper 获得通用 CRUD，租户条件由拦截器自动追加。
 */
@Mapper
public interface PetMapper extends BaseMapper<Pet> {
}
