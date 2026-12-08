package com.petclinic.record.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.api.Result;
import com.petclinic.record.dto.FollowUpCreateRequest;
import com.petclinic.record.dto.FollowUpQueryRequest;
import com.petclinic.record.dto.FollowUpUpdateRequest;
import com.petclinic.record.dto.FollowUpVO;
import com.petclinic.record.service.FollowUpService;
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
 * 随访计划接口。
 *
 * <p>路径经网关 StripPrefix 后为 /api/record/follow-ups/**。
 * 医生端开具随访，主人端查看提醒并标记完成。</p>
 */
@RestController
@RequestMapping("/follow-ups")
@RequiredArgsConstructor
public class FollowUpController {

    private final FollowUpService followUpService;

    /** 创建随访计划（医生） */
    @PostMapping
    public Result<FollowUpVO> create(@Valid @RequestBody FollowUpCreateRequest request) {
        return Result.ok(followUpService.create(request));
    }

    /** 分页查询随访计划 */
    @GetMapping
    public Result<IPage<FollowUpVO>> page(FollowUpQueryRequest request) {
        return Result.ok(followUpService.page(request));
    }

    /** 更新随访计划（完成 / 取消 / 调整） */
    @PutMapping("/{id}")
    public Result<FollowUpVO> update(@PathVariable Long id, @Valid @RequestBody FollowUpUpdateRequest request) {
        return Result.ok(followUpService.update(id, request));
    }
}
