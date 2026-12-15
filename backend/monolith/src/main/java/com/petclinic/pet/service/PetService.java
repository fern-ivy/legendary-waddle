package com.petclinic.pet.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.pet.dto.PetCreateRequest;
import com.petclinic.pet.dto.PetOwnerVO;
import com.petclinic.pet.dto.PetQueryRequest;
import com.petclinic.pet.dto.PetUpdateRequest;
import com.petclinic.pet.dto.PetVO;

/**
 * 宠物档案业务接口。
 */
public interface PetService {

    /** 新增宠物（主人=当前登录用户） */
    PetVO create(PetCreateRequest request);

    /** 分页查询当前用户的宠物 */
    IPage<PetVO> page(PetQueryRequest request);

    /** 查询单个宠物（含主人校验） */
    PetVO getById(Long id);

    /** 更新宠物（含主人校验） */
    PetVO update(Long id, PetUpdateRequest request);

    /** 删除宠物（逻辑删除，含主人校验） */
    void delete(Long id);

    /** 查询宠物归属（内部服务间调用，不做主人校验，仅返回 petId/ownerId） */
    PetOwnerVO getOwner(Long id);
}
