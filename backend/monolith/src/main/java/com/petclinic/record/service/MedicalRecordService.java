package com.petclinic.record.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.record.dto.MedicalRecordCreateRequest;
import com.petclinic.record.dto.MedicalRecordQueryRequest;
import com.petclinic.record.dto.MedicalRecordUpdateRequest;
import com.petclinic.record.dto.MedicalRecordVO;

/**
 * 病历业务接口。
 */
public interface MedicalRecordService {

    /** 创建病历（敏感字段加密落库 + 处方明细 + 审计） */
    MedicalRecordVO create(MedicalRecordCreateRequest request);

    /** 分页查询病历（解密返回） */
    IPage<MedicalRecordVO> page(MedicalRecordQueryRequest request);

    /** 查询单条病历（解密返回，记录审计） */
    MedicalRecordVO getById(Long id);

    /** 更新病历（重新加密 + 处方联动 + 审计） */
    MedicalRecordVO update(Long id, MedicalRecordUpdateRequest request);
}
