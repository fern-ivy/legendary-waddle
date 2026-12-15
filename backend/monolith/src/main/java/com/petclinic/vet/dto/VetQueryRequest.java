package com.petclinic.vet.dto;

import lombok.Data;

/**
 * 医生分页查询请求。关键字按姓名/专长模糊匹配。
 */
@Data
public class VetQueryRequest {

    /** 当前页，从 1 开始 */
    private long pageNum = 1;

    /** 每页条数 */
    private long pageSize = 10;

    /** 关键字：姓名或专长模糊匹配 */
    private String keyword;

    /** 专长过滤，可为空 */
    private String specialty;

    /** 按账号 ID 精确匹配（医生登录后定位自己的医生档案） */
    private Long userId;
}
