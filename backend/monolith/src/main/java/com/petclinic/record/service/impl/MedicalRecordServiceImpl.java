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
import com.petclinic.pharmacy.dto.StockChangeRequest;
import com.petclinic.pharmacy.entity.Drug;
import com.petclinic.pharmacy.mapper.DrugMapper;
import com.petclinic.pharmacy.service.PharmacyService;
import com.petclinic.record.crypto.AesGcmCipher;
import com.petclinic.record.dto.MedicalRecordCreateRequest;
import com.petclinic.record.dto.MedicalRecordQueryRequest;
import com.petclinic.record.dto.MedicalRecordUpdateRequest;
import com.petclinic.record.dto.MedicalRecordVO;
import com.petclinic.record.dto.PrescriptionItemRequest;
import com.petclinic.record.entity.FollowUpPlan;
import com.petclinic.record.mapper.FollowUpPlanMapper;
import com.petclinic.record.dto.PrescriptionVO;
import com.petclinic.record.entity.AuditLog;
import com.petclinic.record.entity.MedicalRecord;
import com.petclinic.record.entity.Prescription;
import com.petclinic.record.mapper.AuditLogMapper;
import com.petclinic.record.mapper.MedicalRecordMapper;
import com.petclinic.record.mapper.PrescriptionMapper;
import com.petclinic.record.service.MedicalRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 病历业务实现。
 *
 * <p><b>核心安全设计</b>：</p>
 * <ul>
 *   <li>主诉/诊断/处方在写入前用 AES-256-GCM 加密，读出后解密，DB 中只有密文；</li>
 *   <li>每次加密随机 IV，密文+IV 以 Base64 存 VARBINARY 列；</li>
 *   <li>病历不做删除（医疗数据只追加），保留完整审计链；</li>
 *   <li>处方明细一对多，随病历联动维护（先删后插）。</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class MedicalRecordServiceImpl implements MedicalRecordService {

    private final MedicalRecordMapper medicalRecordMapper;
    private final PrescriptionMapper prescriptionMapper;
    private final AuditLogMapper auditLogMapper;
    private final AesGcmCipher aesGcmCipher;
    private final PetService petService;
    private final PharmacyService pharmacyService;
    private final DrugMapper drugMapper;
    private final FollowUpPlanMapper followUpPlanMapper;

    @Value("${petclinic.crypto.key-version:1}")
    private Integer keyVersion;

    @Override
    @Transactional
    public MedicalRecordVO create(MedicalRecordCreateRequest request) {
        MedicalRecord record = new MedicalRecord();
        record.setAppointmentId(request.getAppointmentId());
        record.setPetId(request.getPetId());
        record.setVetId(request.getVetId());
        // 敏感字段加密后落库
        record.setChiefComplaint(aesGcmCipher.encrypt(request.getChiefComplaint()));
        record.setDiagnosis(aesGcmCipher.encrypt(request.getDiagnosis()));
        record.setPrescription(aesGcmCipher.encrypt(request.getPrescription() == null ? "" : request.getPrescription()));
        record.setEncKeyVersion(keyVersion);

        medicalRecordMapper.insert(record);

        // 处方明细（create 时对关联药品扣库存）
        replacePrescriptions(record.getId(), request.getPrescriptionItems(), true);

        // 审计
        audit("CREATE_RECORD", "record:" + record.getId(), null, digest(request.getDiagnosis()));

        return decryptToVO(record, listPrescriptions(record.getId()));
    }

    @Override
    public IPage<MedicalRecordVO> page(MedicalRecordQueryRequest request) {
        // 归属校验：主人（OWNER）只能查自己名下的宠物病历
        if (isOwnerOnly()) {
            if (request.getPetId() == null) {
                // 主人必须按宠物过滤，禁止跨宠物拉全量病历
                throw new BizException(ErrorCode.FORBIDDEN, "仅可查询本人名下宠物的病历");
            }
            assertOwnedPet(request.getPetId());
        }

        LambdaQueryWrapper<MedicalRecord> wrapper = new LambdaQueryWrapper<MedicalRecord>()
                .eq(request.getPetId() != null, MedicalRecord::getPetId, request.getPetId())
                .eq(request.getVetId() != null, MedicalRecord::getVetId, request.getVetId());

        // 只看带随访计划的病历：取随访表中的 record_id 集合过滤
        if (Boolean.TRUE.equals(request.getHasFollowUp())) {
            List<Long> fuRecordIds = followUpPlanMapper.selectList(
                    new LambdaQueryWrapper<FollowUpPlan>()
                            .select(FollowUpPlan::getRecordId)
                            .isNotNull(FollowUpPlan::getRecordId))
                    .stream().map(FollowUpPlan::getRecordId).distinct().toList();
            if (fuRecordIds.isEmpty()) {
                return new Page<>(request.getPageNum(), request.getPageSize());
            }
            wrapper.in(MedicalRecord::getId, fuRecordIds);
        }

        wrapper.orderByDesc(MedicalRecord::getId);

        IPage<MedicalRecord> page = medicalRecordMapper.selectPage(
                new Page<>(request.getPageNum(), request.getPageSize()), wrapper);

        return page.convert(record -> {
            List<PrescriptionVO> items = listPrescriptions(record.getId());
            return decryptToVO(record, items);
        });
    }

    @Override
    public MedicalRecordVO getById(Long id) {
        MedicalRecord record = requireRecord(id);
        // 归属校验：主人只能看自己宠物的病历
        if (isOwnerOnly()) {
            assertOwnedPet(record.getPetId());
        }
        List<PrescriptionVO> items = listPrescriptions(id);

        // 记录查看审计
        audit("VIEW_RECORD", "record:" + id, null, null);

        return decryptToVO(record, items);
    }

    @Override
    @Transactional
    public MedicalRecordVO update(Long id, MedicalRecordUpdateRequest request) {
        MedicalRecord record = requireRecord(id);
        // 归属校验：主人只能改自己宠物的病历（医生/管理员不受限）
        if (isOwnerOnly()) {
            assertOwnedPet(record.getPetId());
        }

        String beforeDigest = digest(decrypt(record.getDiagnosis()));

        if (request.getChiefComplaint() != null) {
            record.setChiefComplaint(aesGcmCipher.encrypt(request.getChiefComplaint()));
        }
        if (request.getDiagnosis() != null) {
            record.setDiagnosis(aesGcmCipher.encrypt(request.getDiagnosis()));
        }
        if (request.getPrescription() != null) {
            record.setPrescription(aesGcmCipher.encrypt(request.getPrescription()));
        }

        medicalRecordMapper.updateById(record);

        // 处方明细联动：null 不修改，否则先删后插（update 不重复扣库存）
        if (request.getPrescriptionItems() != null) {
            replacePrescriptions(id, request.getPrescriptionItems(), false);
        }

        audit("UPDATE_RECORD", "record:" + id, beforeDigest, digest(decrypt(record.getDiagnosis())));

        return decryptToVO(record, listPrescriptions(id));
    }

    // ---- 内部工具 ----

    private MedicalRecord requireRecord(Long id) {
        MedicalRecord record = medicalRecordMapper.selectById(id);
        if (record == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "病历不存在");
        }
        return record;
    }

    /**
     * 当前请求是否为「仅主人」角色（不含医生/管理员）。
     *
     * <p>医生（VET）为诊疗需要可跨宠物查看病历；管理员（ADMIN）可全局查看；
     * 普通主人（OWNER）只能访问自己名下的宠物病历。</p>
     */
    private boolean isOwnerOnly() {
        TenantUser user = TenantContext.get();
        if (user == null || user.getRoles() == null || user.getRoles().isEmpty()) {
            return true; // 无角色信息时按最严格处理
        }
        return !user.getRoles().contains("VET") && !user.getRoles().contains("ADMIN") && !user.getRoles().contains("HOSPITAL");
    }

    /**
     * 校验宠物归属当前用户（主人视角），非本人宠物一律抛「宠物不存在」避免越权探测。
     *
     * <p>单体架构下直接本地调用 pet 模块的 PetService 获取宠物 ownerId。</p>
     */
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
            // 归属校验异常时不放行（fail-closed），避免降级成越权
            throw new BizException(ErrorCode.SYSTEM_ERROR, "归属校验服务暂不可用，请稍后再试");
        }
    }

    /** 查询处方明细 */
    private List<PrescriptionVO> listPrescriptions(Long recordId) {
        return prescriptionMapper.selectList(new LambdaQueryWrapper<Prescription>()
                        .eq(Prescription::getRecordId, recordId))
                .stream()
                .map(this::toPrescriptionVO)
                .collect(Collectors.toList());
    }

    /** 先删后插处方明细；deductStock 为 true 时，对关联了药品 ID 的条目在同一事务内扣减对应药品库存 */
    private void replacePrescriptions(Long recordId, List<PrescriptionItemRequest> items, boolean deductStock) {
        prescriptionMapper.delete(new LambdaQueryWrapper<Prescription>()
                .eq(Prescription::getRecordId, recordId));
        if (CollectionUtils.isEmpty(items)) {
            return;
        }
        Long operatorId = TenantContext.userId();
        for (PrescriptionItemRequest item : items) {
            Prescription p = new Prescription();
            p.setRecordId(recordId);
            p.setDrugId(item.getDrugId());
            // 关联了药品 ID 时，以药品表中的名称为准，避免前端传空名/错名
            if (item.getDrugId() != null) {
                Drug drug = drugMapper.selectById(item.getDrugId());
                if (drug != null) {
                    p.setDrugName(drug.getDrugName());
                } else {
                    p.setDrugName(item.getDrugName());
                }
            } else {
                p.setDrugName(item.getDrugName());
            }
            p.setDosage(item.getDosage());
            p.setUsage(item.getUsage());
            p.setQuantity(item.getQuantity());
            prescriptionMapper.insert(p);

            // 关联了药品 ID 且数量为正数时，扣减库存（乐观锁 CAS，不足则整体回滚）
            if (deductStock && item.getDrugId() != null && item.getQuantity() != null && item.getQuantity() > 0) {
                StockChangeRequest out = new StockChangeRequest();
                out.setDrugId(item.getDrugId());
                out.setType("OUT");
                out.setQuantity(item.getQuantity());
                out.setReason("医生开方出库（病历 #" + recordId + "）");
                pharmacyService.changeStock(out, operatorId);
            }
        }
    }

    private PrescriptionVO toPrescriptionVO(Prescription p) {
        PrescriptionVO vo = new PrescriptionVO();
        vo.setId(p.getId());
        vo.setDrugId(p.getDrugId());
        vo.setDrugName(p.getDrugName());
        vo.setDosage(p.getDosage());
        vo.setUsage(p.getUsage());
        vo.setQuantity(p.getQuantity());
        return vo;
    }

    /** 组装 VO（明文），prescriptionItems 由调用方提供 */
    private MedicalRecordVO toVO(MedicalRecord record, List<PrescriptionVO> items) {
        MedicalRecordVO vo = new MedicalRecordVO();
        vo.setId(record.getId());
        vo.setAppointmentId(record.getAppointmentId());
        vo.setPetId(record.getPetId());
        vo.setVetId(record.getVetId());
        vo.setChiefComplaint(decrypt(record.getChiefComplaint()));
        vo.setDiagnosis(decrypt(record.getDiagnosis()));
        vo.setPrescription(decrypt(record.getPrescription()));
        vo.setPrescriptionItems(items);
        vo.setCreatedAt(record.getCreatedAt());
        vo.setUpdatedAt(record.getUpdatedAt());
        return vo;
    }

    private MedicalRecordVO decryptToVO(MedicalRecord record, List<PrescriptionVO> items) {
        return toVO(record, items);
    }

    private String decrypt(String cipherText) {
        if (!StringUtils.hasText(cipherText)) {
            return "";
        }
        return aesGcmCipher.decrypt(cipherText);
    }

    /** 记录审计日志（存摘要不存明文） */
    private void audit(String action, String resource, String beforeDigest, String afterDigest) {
        TenantUser operator = TenantContext.get();
        AuditLog log = new AuditLog();
        log.setTenantId(TenantContext.tenantId());
        log.setOperatorId(operator == null ? null : operator.getUserId());
        log.setOperatorRole(operator == null || CollectionUtils.isEmpty(operator.getRoles())
                ? "UNKNOWN" : String.join(",", operator.getRoles()));
        log.setAction(action);
        log.setResource(resource);
        log.setBeforeDigest(beforeDigest);
        log.setAfterDigest(afterDigest);
        log.setCreatedAt(LocalDateTime.now());
        auditLogMapper.insert(log);
    }

    /** 计算 SHA-256 摘要（审计用，避免存明文） */
    private String digest(String text) {
        if (text == null) {
            return null;
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("摘要计算失败", e);
        }
    }
}
