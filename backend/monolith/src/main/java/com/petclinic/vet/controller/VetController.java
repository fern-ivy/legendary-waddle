package com.petclinic.vet.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.api.Result;
import com.petclinic.vet.dto.VetCreateRequest;
import com.petclinic.vet.dto.VetOverviewVO;
import com.petclinic.vet.dto.VetQueryRequest;
import com.petclinic.vet.dto.VetUpdateRequest;
import com.petclinic.vet.dto.VetVO;
import com.petclinic.vet.service.VetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 医生接口。
 *
 * <p>路径经网关 StripPrefix 后为 /api/vet/**（见 gateway 路由）。</p>
 */
@RestController
@RequestMapping("/vets")
@RequiredArgsConstructor
public class VetController {

    private final VetService vetService;

    /** 新增医生 */
    @PostMapping
    public Result<VetVO> create(@Valid @RequestBody VetCreateRequest request) {
        return Result.ok(vetService.create(request));
    }

    /** 分页查询医生 */
    @GetMapping
    public Result<IPage<VetVO>> page(VetQueryRequest request) {
        return Result.ok(vetService.page(request));
    }

    /** 查询单个医生 */
    @GetMapping("/{id}")
    public Result<VetVO> get(@PathVariable Long id) {
        return Result.ok(vetService.getById(id));
    }

    /** 更新医生 */
    @PutMapping("/{id}")
    public Result<VetVO> update(@PathVariable Long id, @Valid @RequestBody VetUpdateRequest request) {
        return Result.ok(vetService.update(id, request));
    }

    /** 删除医生（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        vetService.delete(id);
        return Result.ok();
    }

    /** 医生总览（医院端）：每位医生的病例/排班/处方统计 */
    @GetMapping("/overview")
    public Result<List<VetOverviewVO>> overview(
            @RequestParam(required = false) String keyword) {
        return Result.ok(vetService.overview(keyword));
    }
}
