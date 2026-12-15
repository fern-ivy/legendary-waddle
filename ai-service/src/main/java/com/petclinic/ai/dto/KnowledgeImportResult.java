package com.petclinic.ai.dto;

import lombok.Data;

/**
 * 知识导入结果。
 */
@Data
public class KnowledgeImportResult {

    /** 处理的文档数 */
    private int documents;

    /** 切片总数 */
    private int chunks;

    /** 已入库（或降级时已加载）的切片数 */
    private int stored;

    /** 是否降级（PgVector 不可用时仅内存加载） */
    private boolean degraded;
}
