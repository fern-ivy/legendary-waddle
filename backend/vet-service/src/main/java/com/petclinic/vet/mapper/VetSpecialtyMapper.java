package com.petclinic.vet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.vet.entity.VetSpecialty;
import org.apache.ibatis.annotations.Mapper;

/**
 * 医生专长 Mapper。专长随医生 CRUD 联动维护（先删后插）。
 */
@Mapper
public interface VetSpecialtyMapper extends BaseMapper<VetSpecialty> {
}
