package com.petclinic.pet.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 宠物归属信息（内部服务间调用专用）。
 *
 * <p>仅供微服务内部（如病历服务做归属校验）使用，只暴露 {@code petId} 与
 * {@code ownerId} 两个非敏感字段，不包含宠物姓名、头像等业务数据。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PetOwnerVO {

    /** 宠物 ID */
    private Long petId;

    /** 主人 ID */
    private Long ownerId;
}
