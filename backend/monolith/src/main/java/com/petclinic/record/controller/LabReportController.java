package com.petclinic.record.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.api.Result;
import com.petclinic.record.dto.LabReportQueryRequest;
import com.petclinic.record.dto.LabReportVO;
import com.petclinic.record.service.LabReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 检验报告（检查单）接口。
 *
 * <p>路径经前缀补全后为 /api/record/lab-reports/**。
 * 主人端查看自己名下宠物的检查单，医生/管理员可跨宠物查看。</p>
 */
@RestController
@RequestMapping("/lab-reports")
@RequiredArgsConstructor
public class LabReportController {

    private final LabReportService labReportService;

    /** 分页查询检查单 */
    @GetMapping
    public Result<IPage<LabReportVO>> page(LabReportQueryRequest request) {
        return Result.ok(labReportService.page(request));
    }

    /** 查询单条检查单 */
    @GetMapping("/{id}")
    public Result<LabReportVO> get(@PathVariable Long id) {
        return Result.ok(labReportService.getById(id));
    }
}
