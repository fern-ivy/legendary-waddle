package com.petclinic.record.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.api.Result;
import com.petclinic.record.dto.MedicalRecordCreateRequest;
import com.petclinic.record.dto.MedicalRecordQueryRequest;
import com.petclinic.record.dto.MedicalRecordUpdateRequest;
import com.petclinic.record.dto.MedicalRecordVO;
import com.petclinic.record.service.MedicalRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 病历接口。
 *
 * <p>路径经网关 StripPrefix 后为 /api/record/**（见 gateway 路由）。
 * 病历只追加不删除，故不提供 DELETE 接口。</p>
 */
@RestController
@RequestMapping("/records")
@RequiredArgsConstructor
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;

    /** 创建病历 */
    @PostMapping
    public Result<MedicalRecordVO> create(@Valid @RequestBody MedicalRecordCreateRequest request) {
        return Result.ok(medicalRecordService.create(request));
    }

    /** 分页查询病历 */
    @GetMapping
    public Result<IPage<MedicalRecordVO>> page(MedicalRecordQueryRequest request) {
        return Result.ok(medicalRecordService.page(request));
    }

    /** 查询单条病历 */
    @GetMapping("/{id}")
    public Result<MedicalRecordVO> get(@PathVariable Long id) {
        return Result.ok(medicalRecordService.getById(id));
    }

    /** 更新病历 */
    @PutMapping("/{id}")
    public Result<MedicalRecordVO> update(@PathVariable Long id, @Valid @RequestBody MedicalRecordUpdateRequest request) {
        return Result.ok(medicalRecordService.update(id, request));
    }
}
