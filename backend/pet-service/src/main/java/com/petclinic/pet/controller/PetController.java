package com.petclinic.pet.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.api.Result;
import com.petclinic.pet.dto.PetCreateRequest;
import com.petclinic.pet.dto.PetQueryRequest;
import com.petclinic.pet.dto.PetUpdateRequest;
import com.petclinic.pet.dto.PetVO;
import com.petclinic.pet.service.PetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 宠物档案接口。
 *
 * <p>路径经网关 StripPrefix 后为 /api/pet/**（见 gateway 路由）。</p>
 */
@RestController
@RequestMapping("/pets")
@RequiredArgsConstructor
public class PetController {

    private final PetService petService;

    /** 新增宠物 */
    @PostMapping
    public Result<PetVO> create(@Valid @RequestBody PetCreateRequest request) {
        return Result.ok(petService.create(request));
    }

    /** 分页查询当前用户的宠物 */
    @GetMapping
    public Result<IPage<PetVO>> page(PetQueryRequest request) {
        return Result.ok(petService.page(request));
    }

    /** 查询单个宠物 */
    @GetMapping("/{id}")
    public Result<PetVO> get(@PathVariable Long id) {
        return Result.ok(petService.getById(id));
    }

    /** 更新宠物 */
    @PutMapping("/{id}")
    public Result<PetVO> update(@PathVariable Long id, @Valid @RequestBody PetUpdateRequest request) {
        return Result.ok(petService.update(id, request));
    }

    /** 删除宠物（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        petService.delete(id);
        return Result.ok();
    }
}
