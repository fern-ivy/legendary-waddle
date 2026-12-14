package com.petclinic.pharmacy.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import com.petclinic.pharmacy.dto.DrugCreateRequest;
import com.petclinic.pharmacy.dto.DrugQueryRequest;
import com.petclinic.pharmacy.dto.DrugUpdateRequest;
import com.petclinic.pharmacy.dto.DrugVO;
import com.petclinic.pharmacy.dto.StockChangeRequest;
import com.petclinic.pharmacy.dto.StockLogVO;
import com.petclinic.pharmacy.entity.Drug;
import com.petclinic.pharmacy.entity.StockLog;
import com.petclinic.pharmacy.mapper.DrugMapper;
import com.petclinic.pharmacy.mapper.StockLogMapper;
import com.petclinic.pharmacy.service.PharmacyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 药房业务实现。
 *
 * <p>库存扣减采用「数据库乐观锁 CAS」：出库时用
 * {@code UPDATE ... SET stock = stock - ? WHERE id = ? AND stock >= ?}
 * 原子扣减，避免并发超卖；入库同理累加。流水在事务内同步写入。</p>
 */
@Service
@RequiredArgsConstructor
public class PharmacyServiceImpl implements PharmacyService {

    private final DrugMapper drugMapper;
    private final StockLogMapper stockLogMapper;

    @Override
    @Transactional
    public DrugVO createDrug(DrugCreateRequest request) {
        Drug drug = new Drug();
        drug.setDrugName(request.getDrugName());
        drug.setSpec(request.getSpec());
        drug.setManufacturer(request.getManufacturer());
        drug.setApprovalNo(request.getApprovalNo());
        drug.setCategory(request.getCategory());
        drug.setDepartment(request.getDepartment());
        drug.setUnit(StringUtils.hasText(request.getUnit()) ? request.getUnit() : "盒");
        drug.setPrice(request.getPrice());
        drug.setStock(request.getStock() == null ? 0 : request.getStock());
        drug.setWarningStock(request.getWarningStock() == null ? 10 : request.getWarningStock());
        drug.setRemark(request.getRemark());

        drugMapper.insert(drug);

        // 初始库存大于 0 时记一条入库流水
        if (drug.getStock() > 0) {
            writeLog(drug.getId(), "IN", drug.getStock(), 0, drug.getStock(), "初始入库", null);
        }
        return DrugVO.from(drug);
    }

    @Override
    public IPage<DrugVO> pageDrugs(DrugQueryRequest request) {
        LambdaQueryWrapper<Drug> wrapper = new LambdaQueryWrapper<Drug>()
                .and(StringUtils.hasText(request.getKeyword()), w -> w
                        .like(Drug::getDrugName, request.getKeyword())
                        .or()
                        .like(Drug::getManufacturer, request.getKeyword()))
                .eq(StringUtils.hasText(request.getCategory()), Drug::getCategory, request.getCategory())
                .eq(StringUtils.hasText(request.getDepartment()), Drug::getDepartment, request.getDepartment())
                .orderByDesc(Drug::getId);

        IPage<Drug> page = drugMapper.selectPage(
                new Page<>(request.getPageNum(), request.getPageSize()), wrapper);

        IPage<DrugVO> result = page.convert(DrugVO::from);

        // 低库存过滤：在内存中过滤（数据量小，可接受）
        if (Boolean.TRUE.equals(request.getLowStockOnly())) {
            List<DrugVO> filtered = result.getRecords().stream()
                    .filter(DrugVO::getLowStock)
                    .toList();
            result.setRecords(filtered);
            result.setTotal(filtered.size());
        }
        return result;
    }

    @Override
    public DrugVO getDrug(Long id) {
        return DrugVO.from(requireDrug(id));
    }

    @Override
    @Transactional
    public DrugVO updateDrug(Long id, DrugUpdateRequest request) {
        Drug drug = requireDrug(id);

        if (request.getDrugName() != null) drug.setDrugName(request.getDrugName());
        if (request.getSpec() != null) drug.setSpec(request.getSpec());
        if (request.getManufacturer() != null) drug.setManufacturer(request.getManufacturer());
        if (request.getApprovalNo() != null) drug.setApprovalNo(request.getApprovalNo());
        if (request.getCategory() != null) drug.setCategory(request.getCategory());
        if (request.getDepartment() != null) drug.setDepartment(request.getDepartment());
        if (request.getUnit() != null) drug.setUnit(request.getUnit());
        if (request.getPrice() != null) drug.setPrice(request.getPrice());
        if (request.getWarningStock() != null) drug.setWarningStock(request.getWarningStock());
        if (request.getRemark() != null) drug.setRemark(request.getRemark());

        drugMapper.updateById(drug);
        return DrugVO.from(drug);
    }

    @Override
    @Transactional
    public void deleteDrug(Long id) {
        requireDrug(id);
        drugMapper.deleteById(id);
    }

    @Override
    @Transactional
    public StockLogVO changeStock(StockChangeRequest request, Long operatorId) {
        Drug drug = requireDrug(request.getDrugId());
        String type = request.getType();
        int qty = request.getQuantity();
        int before;
        int after;
        int updated;

        if ("OUT".equals(type)) {
            // 出库：乐观锁 CAS，库存不足则失败
            updated = drugMapper.update(null, new LambdaUpdateWrapper<Drug>()
                    .eq(Drug::getId, drug.getId())
                    .ge(Drug::getStock, qty)
                    .setSql("stock = stock - " + qty));
            if (updated == 0) {
                throw new BizException(ErrorCode.STOCK_NOT_ENOUGH);
            }
            Drug fresh = drugMapper.selectById(drug.getId());
            after = fresh.getStock();
            before = after + qty;
        } else if ("IN".equals(type)) {
            updated = drugMapper.update(null, new LambdaUpdateWrapper<Drug>()
                    .eq(Drug::getId, drug.getId())
                    .setSql("stock = stock + " + qty));
            if (updated == 0) {
                throw new BizException(ErrorCode.NOT_FOUND, "药品不存在");
            }
            Drug fresh = drugMapper.selectById(drug.getId());
            after = fresh.getStock();
            before = after - qty;
        } else {
            throw new BizException(ErrorCode.PARAM_INVALID, "变动类型只能为 IN 或 OUT");
        }

        StockLog log = writeLog(drug.getId(), type, qty, before, after, request.getReason(), operatorId);
        StockLogVO vo = StockLogVO.from(log);
        vo.setDrugName(drug.getDrugName());
        return vo;
    }

    @Override
    public IPage<StockLogVO> pageStockLogs(Long drugId, long pageNum, long pageSize) {
        LambdaQueryWrapper<StockLog> wrapper = new LambdaQueryWrapper<StockLog>()
                .eq(drugId != null, StockLog::getDrugId, drugId)
                .orderByDesc(StockLog::getId);

        IPage<StockLog> page = stockLogMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return page.convert(log -> {
            StockLogVO vo = StockLogVO.from(log);
            if (log.getDrugId() != null) {
                Drug drug = drugMapper.selectById(log.getDrugId());
                if (drug != null) {
                    vo.setDrugName(drug.getDrugName());
                }
            }
            return vo;
        });
    }

    /** 查询药品，不存在则抛业务异常 */
    private Drug requireDrug(Long id) {
        Drug drug = drugMapper.selectById(id);
        if (drug == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "药品不存在");
        }
        return drug;
    }

    /** 写库存流水 */
    private StockLog writeLog(Long drugId, String type, int qty, int before, int after,
                              String reason, Long operatorId) {
        StockLog log = new StockLog();
        log.setDrugId(drugId);
        log.setType(type);
        log.setQuantity(qty);
        log.setBeforeStock(before);
        log.setAfterStock(after);
        log.setReason(reason);
        log.setOperatorId(operatorId);
        stockLogMapper.insert(log);
        return log;
    }
}
