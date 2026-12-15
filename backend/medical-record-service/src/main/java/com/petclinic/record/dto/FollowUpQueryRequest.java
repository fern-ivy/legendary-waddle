package com.petclinic.record.dto;

import lombok.Data;

/**
 * 随访计划分页查询请求。按宠物 / 医生 / 状态过滤。
 */
@Data
public class FollowUpQueryRequest {

    /** 当前页，从 1 开始 */
    private long pageNum = 1;

    /** 每页条数 */
    private long pageSize = 10;

    /** 宠物 ID 过滤 */
    private Long petId;

    /** 医生 ID 过滤 */
    private Long vetId;

    /** 状态过滤：PENDING / DONE / CANCELLED */
    private String status;
}
