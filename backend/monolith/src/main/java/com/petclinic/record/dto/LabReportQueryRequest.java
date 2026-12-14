package com.petclinic.record.dto;

import lombok.Data;

/**
 * 检验报告（检查单）分页查询请求。
 *
 * <p>主人（OWNER）角色仅能查询自己名下宠物的检查单，需携带 petId；
 * 医生/管理员可按 petId 过滤或跨宠物查看。</p>
 */
@Data
public class LabReportQueryRequest {

    /** 当前页，从 1 开始 */
    private long pageNum = 1;

    /** 每页条数 */
    private long pageSize = 10;

    /** 宠物 ID 过滤（可选；主人角色必须传） */
    private Long petId;
}
