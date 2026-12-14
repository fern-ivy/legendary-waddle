package com.petclinic.pharmacy.dto;

import lombok.Data;

/**
 * 药品分页查询请求。
 */
@Data
public class DrugQueryRequest {

    /** 当前页，从 1 开始 */
    private long pageNum = 1;

    /** 每页条数 */
    private long pageSize = 10;

    /** 关键字：药品名/厂家模糊匹配 */
    private String keyword;

    /** 分类过滤 */
    private String category;

    /** 科室过滤 */
    private String department;

    /** 是否只看低库存（库存 <= 预警阈值） */
    private Boolean lowStockOnly;
}
