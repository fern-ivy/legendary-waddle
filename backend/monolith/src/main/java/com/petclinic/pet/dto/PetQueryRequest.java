package com.petclinic.pet.dto;

import lombok.Data;

/**
 * 宠物分页查询请求。当前登录用户只能看到自己的宠物，species/name 作附加过滤。
 */
@Data
public class PetQueryRequest {

    /** 当前页，从 1 开始 */
    private long pageNum = 1;

    /** 每页条数 */
    private long pageSize = 10;

    /** 物种过滤：犬/猫/其他，可为空 */
    private String species;

    /** 宠物名关键字，模糊匹配（工作人员查询时同时匹配宠物名与主人姓名/账号） */
    private String keyword;

    /** 按医生筛选：只返回该医生治疗过（有病历）的宠物 */
    private Long vetId;
}
