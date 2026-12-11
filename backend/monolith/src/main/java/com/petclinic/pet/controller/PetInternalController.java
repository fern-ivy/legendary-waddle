package com.petclinic.pet.controller;

import com.petclinic.common.api.Result;
import com.petclinic.pet.dto.PetOwnerVO;
import com.petclinic.pet.service.PetService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 宠物归属查询（内部服务间调用专用）。
 *
 * <p>供其他微服务（如病历服务做越权校验）通过 Feign 调用，只返回
 * {@code petId}/{@code ownerId} 两个非敏感字段。不做主人校验，由调用方判断权限。</p>
 *
 * <p>注意：该接口不承载敏感数据，仅为归属判定提供依据；真正的宠物详情
 * 与病历数据仍由各服务按角色 + 归属双重校验保护。</p>
 */
@RestController
@RequestMapping("/internal/pets")
@RequiredArgsConstructor
public class PetInternalController {

    private final PetService petService;

    /** 查询宠物归属（ownerId） */
    @GetMapping("/{id}/owner")
    public Result<PetOwnerVO> getOwner(@PathVariable Long id) {
        return Result.ok(petService.getOwner(id));
    }
}
