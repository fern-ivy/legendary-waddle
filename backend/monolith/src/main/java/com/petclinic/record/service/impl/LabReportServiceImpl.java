package com.petclinic.record.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.common.tenant.TenantUser;
import com.petclinic.pet.dto.PetOwnerVO;
import com.petclinic.pet.service.PetService;
import com.petclinic.record.crypto.AesGcmCipher;
import com.petclinic.record.dto.LabReportQueryRequest;
import com.petclinic.record.dto.LabReportVO;
import com.petclinic.record.entity.LabReport;
import com.petclinic.record.mapper.LabReportMapper;
import com.petclinic.record.service.LabReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 检验报告（检查单）业务实现。
 *
 * <p>安全设计：报告内容以 AES-256-GCM 密文落库，读出时解密；
 * 主人角色仅能查看自己名下宠物的检查单，防止越权。</p>
 */
@Service
@RequiredArgsConstructor
public class LabReportServiceImpl implements LabReportService {

    private final LabReportMapper labReportMapper;
    private final AesGcmCipher aesGcmCipher;
    private final PetService petService;

    @Override
    public IPage<LabReportVO> page(LabReportQueryRequest request) {
        // 主人（OWNER）只能查自己名下宠物的检查单
        if (isOwnerOnly()) {
            if (request.getPetId() == null) {
                throw new BizException(ErrorCode.FORBIDDEN, "仅可查询本人名下宠物的检查单");
            }
            assertOwnedPet(request.getPetId());
        }

        LambdaQueryWrapper<LabReport> wrapper = new LambdaQueryWrapper<LabReport>()
                .eq(request.getPetId() != null, LabReport::getPetId, request.getPetId())
                .orderByDesc(LabReport::getCreatedAt);

        IPage<LabReport> page = labReportMapper.selectPage(
                new Page<>(request.getPageNum(), request.getPageSize()), wrapper);

        return page.convert(this::toVO);
    }

    @Override
    public LabReportVO getById(Long id) {
        LabReport report = labReportMapper.selectById(id);
        if (report == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "检查单不存在");
        }
        // 主人仅能看自己宠物的检查单
        if (isOwnerOnly()) {
            assertOwnedPet(report.getPetId());
        }
        return toVO(report);
    }

    // ---- 内部工具 ----

    /** 当前请求是否为「仅主人」角色（不含医生/管理员）。 */
    private boolean isOwnerOnly() {
        TenantUser user = TenantContext.get();
        if (user == null || user.getRoles() == null || user.getRoles().isEmpty()) {
            return true;
        }
        return !user.getRoles().contains("VET") && !user.getRoles().contains("ADMIN") && !user.getRoles().contains("HOSPITAL");
    }

    /** 校验宠物归属当前用户（主人视角），非本人宠物一律抛「宠物不存在」避免越权探测。 */
    private void assertOwnedPet(Long petId) {
        Long userId = TenantContext.userId();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "未登录");
        }
        try {
            PetOwnerVO owner = petService.getOwner(petId);
            if (owner == null) {
                throw new BizException(ErrorCode.NOT_FOUND, "宠物不存在");
            }
            Long ownerId = owner.getOwnerId();
            if (ownerId == null || !ownerId.equals(userId)) {
                throw new BizException(ErrorCode.NOT_FOUND, "宠物不存在");
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "归属校验服务暂不可用，请稍后再试");
        }
    }

    private LabReportVO toVO(LabReport r) {
        String plain = decrypt(r.getContent());
        return LabReportVO.from(r, plain);
    }

    private String decrypt(String cipherText) {
        if (!StringUtils.hasText(cipherText)) {
            return "";
        }
        return aesGcmCipher.decrypt(cipherText);
    }
}
