package com.petclinic.pharmacy.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.common.api.Result;
import com.petclinic.common.tenant.TenantContext;
import com.petclinic.pharmacy.dto.StockChangeRequest;
import com.petclinic.pharmacy.dto.StockLogVO;
import com.petclinic.pharmacy.service.PharmacyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 库存管理接口。
 *
 * <p>路径经 ModuleApiPrefixConfig 补 /api/pharmacy 前缀，对外为 /api/pharmacy/stock。</p>
 */
@RestController
@RequestMapping("/stock")
@RequiredArgsConstructor
public class StockController {

    private final PharmacyService pharmacyService;

    /** 库存变动（入库/出库） */
    @PostMapping("/change")
    public Result<StockLogVO> change(@Valid @RequestBody StockChangeRequest request) {
        Long operatorId = TenantContext.userId();
        return Result.ok(pharmacyService.changeStock(request, operatorId));
    }

    /** 分页查询库存流水 */
    @GetMapping("/logs")
    public Result<IPage<StockLogVO>> logs(@RequestParam(required = false) Long drugId,
                                          @RequestParam(defaultValue = "1") long pageNum,
                                          @RequestParam(defaultValue = "20") long pageSize) {
        return Result.ok(pharmacyService.pageStockLogs(drugId, pageNum, pageSize));
    }
}
