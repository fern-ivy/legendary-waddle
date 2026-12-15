package com.petclinic.pharmacy.dto;

import com.petclinic.pharmacy.entity.StockLog;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 库存流水视图对象。
 */
@Data
public class StockLogVO {

    private Long id;
    private Long drugId;
    private String drugName;
    private String type;
    private Integer quantity;
    private Integer beforeStock;
    private Integer afterStock;
    private String reason;
    private Long operatorId;
    private LocalDateTime createdAt;

    public static StockLogVO from(StockLog log) {
        StockLogVO vo = new StockLogVO();
        vo.setId(log.getId());
        vo.setDrugId(log.getDrugId());
        vo.setType(log.getType());
        vo.setQuantity(log.getQuantity());
        vo.setBeforeStock(log.getBeforeStock());
        vo.setAfterStock(log.getAfterStock());
        vo.setReason(log.getReason());
        vo.setOperatorId(log.getOperatorId());
        vo.setCreatedAt(log.getCreatedAt());
        return vo;
    }
}
