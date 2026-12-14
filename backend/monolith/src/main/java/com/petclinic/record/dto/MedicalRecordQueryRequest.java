package com.petclinic.record.dto;

import lombok.Data;

/**
 * 病历分页查询请求。按宠物 / 医生过滤。
 */
@Data
public class MedicalRecordQueryRequest {

    /** 当前页，从 1 开始 */
    private long pageNum = 1;

    /** 每页条数 */
    private long pageSize = 10;

    /** 宠物 ID 过滤 */
    private Long petId;

    /** 医生 ID 过滤 */
    private Long vetId;

    /** true 时只返回关联了随访计划的病历 */
    private Boolean hasFollowUp;
}
