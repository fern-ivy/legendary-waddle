package com.petclinic.record.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.record.dto.LabReportQueryRequest;
import com.petclinic.record.dto.LabReportVO;

/**
 * 检验报告（检查单）业务接口。
 */
public interface LabReportService {

    /** 分页查询检查单（主人仅能查自己名下宠物） */
    IPage<LabReportVO> page(LabReportQueryRequest request);

    /** 查询单条检查单（含归属校验） */
    LabReportVO getById(Long id);
}
