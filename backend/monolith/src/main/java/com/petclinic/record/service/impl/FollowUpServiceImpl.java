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
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.common.tenant.TenantUser;
import com.petclinic.pet.entity.Pet;
import com.petclinic.pet.mapper.PetMapper;
import com.petclinic.vet.entity.Vet;
import com.petclinic.vet.mapper.VetMapper;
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
    private final PetMapper petMapper;
    private final VetMapper vetMapper;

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

        // 越权防护：主人仅能查看自己名下宠物的随访计划，工作人员（VET/ADMIN/HOSPITAL）可看全部
        Long currentUserId = TenantContext.userId();
        if (currentUserId != null && !isStaff()) {
            java.util.List<Long> myPetIds = petMapper.selectList(
                            new LambdaQueryWrapper<Pet>().eq(Pet::getOwnerId, currentUserId).select(Pet::getId))
                    .stream().map(Pet::getId).collect(java.util.stream.Collectors.toList());
            if (myPetIds.isEmpty()) {
                return new Page<>(request.getPageNum(), request.getPageSize());
            }
            wrapper.in(FollowUpPlan::getPetId, myPetIds);
        }

        IPage<FollowUpPlan> page = followUpPlanMapper.selectPage(
                new Page<>(request.getPageNum(), request.getPageSize()), wrapper);

        IPage<FollowUpVO> voPage = page.convert(this::toVO);
        fillNames(voPage.getRecords());
        return voPage;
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
        FollowUpVO vo = toVO(plan);
        fillNames(java.util.Collections.singletonList(vo));
        return vo;
    }

    // ---- 内部工具 ----

    /** 批量填充宠物名与医生名，避免 N+1 查询 */
    private void fillNames(java.util.List<FollowUpVO> vos) {
        if (vos == null || vos.isEmpty()) {
            return;
        }
        java.util.Set<Long> petIds = new java.util.HashSet<>();
        java.util.Set<Long> vetIds = new java.util.HashSet<>();
        for (FollowUpVO vo : vos) {
            if (vo.getPetId() != null) petIds.add(vo.getPetId());
            if (vo.getVetId() != null) vetIds.add(vo.getVetId());
        }
        java.util.Map<Long, String> petNames = petIds.isEmpty() ? java.util.Map.of()
                : petMapper.selectList(new LambdaQueryWrapper<Pet>().in(Pet::getId, petIds))
                        .stream().collect(java.util.stream.Collectors.toMap(Pet::getId,
                                p -> p.getName() != null ? p.getName() : ("宠物 #" + p.getId()), (a, b) -> a));
        java.util.Map<Long, String> vetNames = vetIds.isEmpty() ? java.util.Map.of()
                : vetMapper.selectList(new LambdaQueryWrapper<Vet>().in(Vet::getId, vetIds))
                        .stream().collect(java.util.stream.Collectors.toMap(Vet::getId,
                                v -> v.getRealName() != null ? v.getRealName() : ("医生 #" + v.getId()), (a, b) -> a));
        for (FollowUpVO vo : vos) {
            vo.setPetName(petNames.getOrDefault(vo.getPetId(), "宠物 #" + vo.getPetId()));
            vo.setVetName(vetNames.getOrDefault(vo.getVetId(), "医生 #" + vo.getVetId()));
        }
    }

    private FollowUpPlan requirePlan(Long id) {
        FollowUpPlan plan = followUpPlanMapper.selectById(id);
        if (plan == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "随访计划不存在");
        }
        // 越权防护：主人仅能操作自己名下宠物的随访计划
        Long currentUserId = TenantContext.userId();
        if (currentUserId != null && !isStaff()) {
            Long owned = petMapper.selectCount(
                    new LambdaQueryWrapper<Pet>().eq(Pet::getId, plan.getPetId()).eq(Pet::getOwnerId, currentUserId));
            if (owned == null || owned == 0) {
                throw new BizException(ErrorCode.NOT_FOUND, "随访计划不存在");
            }
        }
        return plan;
    }

    /** 当前请求是否为「工作人员」（医生/管理员/医院） */
    private boolean isStaff() {
        TenantUser user = TenantContext.get();
        if (user == null || user.getRoles() == null || user.getRoles().isEmpty()) {
            return false;
        }
        return user.getRoles().contains("VET")
                || user.getRoles().contains("ADMIN")
                || user.getRoles().contains("HOSPITAL");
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
