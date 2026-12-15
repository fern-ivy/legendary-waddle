package com.petclinic.pharmacy.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petclinic.pharmacy.entity.StockLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 库存流水 Mapper。
 */
@Mapper
public interface StockLogMapper extends BaseMapper<StockLog> {
}
