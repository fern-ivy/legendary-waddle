package com.petclinic.vet.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.vet.dto.VetCreateRequest;
import com.petclinic.vet.dto.VetOverviewVO;
import com.petclinic.vet.dto.VetQueryRequest;
import com.petclinic.vet.dto.VetUpdateRequest;
import com.petclinic.vet.dto.VetVO;

import java.util.List;

/**
 * 医生业务接口。
 */
public interface VetService {

    /** 新增医生（含专长） */
    VetVO create(VetCreateRequest request);

    /** 分页查询医生 */
    IPage<VetVO> page(VetQueryRequest request);

    /** 查询单个医生（含专长） */
    VetVO getById(Long id);

    /** 更新医生（含专长联动） */
    VetVO update(Long id, VetUpdateRequest request);

    /** 删除医生（逻辑删除，连带清理专长） */
    void delete(Long id);

    /** 医生总览（医院端）：聚合每位医生的病例/排班/处方统计 */
    List<VetOverviewVO> overview(String keyword);
}
