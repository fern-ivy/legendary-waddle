package com.petclinic.record.client;

import com.petclinic.common.api.Result;
import com.petclinic.record.client.dto.PetOwnerVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 宠物服务 Feign 客户端（用于病历归属校验）。
 *
 * <p>通过 Nacos 服务发现直连 {@code pet-service}，不走网关，避免网关 StripPrefix
 * 与鉴权路径干扰。只调用内部接口 {@code GET /internal/pets/{id}/owner}。</p>
 */
@FeignClient(name = "pet-service", contextId = "recordPetClient")
public interface PetClient {

    /** 查询宠物归属（ownerId），不做主人校验 */
    @GetMapping("/internal/pets/{id}/owner")
    Result<PetOwnerVO> getOwner(@PathVariable("id") Long id);
}
