package com.petclinic.pharmacy.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.pharmacy.dto.DrugCreateRequest;
import com.petclinic.pharmacy.dto.DrugQueryRequest;
import com.petclinic.pharmacy.dto.DrugUpdateRequest;
import com.petclinic.pharmacy.dto.DrugVO;
import com.petclinic.pharmacy.dto.StockChangeRequest;
import com.petclinic.pharmacy.dto.StockLogVO;

/**
 * 药房业务接口：药品档案 + 库存管理。
 */
public interface PharmacyService {

    /** 药品登记 */
    DrugVO createDrug(DrugCreateRequest request);

    /** 分页查询药品 */
    IPage<DrugVO> pageDrugs(DrugQueryRequest request);

    /** 查询单个药品 */
    DrugVO getDrug(Long id);

    /** 更新药品档案 */
    DrugVO updateDrug(Long id, DrugUpdateRequest request);

    /** 删除药品（逻辑删除） */
    void deleteDrug(Long id);

    /** 库存变动（入库/出库，乐观锁防超卖） */
    StockLogVO changeStock(StockChangeRequest request, Long operatorId);

    /** 分页查询库存流水 */
    IPage<StockLogVO> pageStockLogs(Long drugId, long pageNum, long pageSize);
}
