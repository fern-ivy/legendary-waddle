package com.petclinic.record.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.petclinic.record.dto.FollowUpCreateRequest;
import com.petclinic.record.dto.FollowUpQueryRequest;
import com.petclinic.record.dto.FollowUpUpdateRequest;
import com.petclinic.record.dto.FollowUpVO;

/**
 * 随访计划服务。
 */
public interface FollowUpService {

    /** 创建随访计划 */
    FollowUpVO create(FollowUpCreateRequest request);

    /** 分页查询随访计划 */
    IPage<FollowUpVO> page(FollowUpQueryRequest request);

    /** 更新随访计划（完成 / 取消 / 调整） */
    FollowUpVO update(Long id, FollowUpUpdateRequest request);
}
