package com.petclinic.pharmacy.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.api.Result;
import com.petclinic.pharmacy.dto.DrugCreateRequest;
import com.petclinic.pharmacy.dto.DrugQueryRequest;
import com.petclinic.pharmacy.dto.DrugUpdateRequest;
import com.petclinic.pharmacy.dto.DrugVO;
import com.petclinic.pharmacy.service.PharmacyService;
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
 * 药品档案接口。
 *
 * <p>路径经 ModuleApiPrefixConfig 补 /api/pharmacy 前缀，对外为 /api/pharmacy/drugs。</p>
 */
@RestController
@RequestMapping("/drugs")
@RequiredArgsConstructor
public class DrugController {

    private final PharmacyService pharmacyService;

    /** 药品登记 */
    @PostMapping
    public Result<DrugVO> create(@Valid @RequestBody DrugCreateRequest request) {
        return Result.ok(pharmacyService.createDrug(request));
    }

    /** 分页查询药品 */
    @GetMapping
    public Result<IPage<DrugVO>> page(DrugQueryRequest request) {
        return Result.ok(pharmacyService.pageDrugs(request));
    }

    /** 查询单个药品 */
    @GetMapping("/{id}")
    public Result<DrugVO> get(@PathVariable Long id) {
        return Result.ok(pharmacyService.getDrug(id));
    }

    /** 更新药品档案 */
    @PutMapping("/{id}")
    public Result<DrugVO> update(@PathVariable Long id, @Valid @RequestBody DrugUpdateRequest request) {
        return Result.ok(pharmacyService.updateDrug(id, request));
    }

    /** 删除药品（逻辑删除） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        pharmacyService.deleteDrug(id);
        return Result.ok();
    }
}
