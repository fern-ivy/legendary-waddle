package com.petclinic.record.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.record.dto.FollowUpCreateRequest;
import com.petclinic.record.dto.FollowUpQueryRequest;
import com.petclinic.record.dto.FollowUpUpdateRequest;
import com.petclinic.record.dto.FollowUpVO;
import com.petclinic.record.entity.FollowUpPlan;
import com.petclinic.record.mapper.FollowUpPlanMapper;
import com.petclinic.record.service.FollowUpService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 随访计划业务实现。
 *
 * <p>医生接诊后开具随访计划，主人端查看并标记完成。
 * 状态流转：PENDING → DONE / CANCELLED（医疗数据不删除，取消为软状态）。</p>
 */
@Service
@RequiredArgsConstructor
public class FollowUpServiceImpl implements FollowUpService {

    private final FollowUpPlanMapper followUpPlanMapper;

    @Override
    @Transactional
    public FollowUpVO create(FollowUpCreateRequest request) {
        FollowUpPlan plan = new FollowUpPlan();
        plan.setRecordId(request.getRecordId());
        plan.setPetId(request.getPetId());
        plan.setVetId(request.getVetId());
        plan.setType(request.getType());
        plan.setTitle(request.getTitle());
        plan.setContent(request.getContent());
        plan.setPlannedDate(request.getPlannedDate());
        plan.setStatus("PENDING");

        followUpPlanMapper.insert(plan);
        return toVO(plan);
    }

    @Override
    public IPage<FollowUpVO> page(FollowUpQueryRequest request) {
        LambdaQueryWrapper<FollowUpPlan> wrapper = new LambdaQueryWrapper<FollowUpPlan>()
                .eq(request.getPetId() != null, FollowUpPlan::getPetId, request.getPetId())
                .eq(request.getVetId() != null, FollowUpPlan::getVetId, request.getVetId())
                .eq(StringUtils.hasText(request.getStatus()), FollowUpPlan::getStatus, request.getStatus())
                .orderByAsc(FollowUpPlan::getPlannedDate)
                .orderByDesc(FollowUpPlan::getId);

        IPage<FollowUpPlan> page = followUpPlanMapper.selectPage(
                new Page<>(request.getPageNum(), request.getPageSize()), wrapper);

        return page.convert(this::toVO);
    }

    @Override
    @Transactional
    public FollowUpVO update(Long id, FollowUpUpdateRequest request) {
        FollowUpPlan plan = requirePlan(id);

        plan.setStatus(request.getStatus());
        if (request.getTitle() != null) {
            plan.setTitle(request.getTitle());
        }
        if (request.getContent() != null) {
            plan.setContent(request.getContent());
        }
        if (request.getPlannedDate() != null) {
            plan.setPlannedDate(request.getPlannedDate());
        }

        followUpPlanMapper.updateById(plan);
        return toVO(plan);
    }

    // ---- 内部工具 ----

    private FollowUpPlan requirePlan(Long id) {
        FollowUpPlan plan = followUpPlanMapper.selectById(id);
        if (plan == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "随访计划不存在");
        }
        return plan;
    }

    private FollowUpVO toVO(FollowUpPlan plan) {
        FollowUpVO vo = new FollowUpVO();
        vo.setId(plan.getId());
        vo.setRecordId(plan.getRecordId());
        vo.setPetId(plan.getPetId());
        vo.setVetId(plan.getVetId());
        vo.setType(plan.getType());
        vo.setTitle(plan.getTitle());
        vo.setContent(plan.getContent());
        vo.setPlannedDate(plan.getPlannedDate());
        vo.setStatus(plan.getStatus());
        vo.setCreatedAt(plan.getCreatedAt());
        vo.setUpdatedAt(plan.getUpdatedAt());
        return vo;
    }
}
