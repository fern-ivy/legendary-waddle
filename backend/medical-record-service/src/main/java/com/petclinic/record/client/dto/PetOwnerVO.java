package com.petclinic.record.client.dto;

import lombok.Data;

/**
 * 宠物归属视图对象（与 pet-service 的 PetOwnerVO 结构一致）。
 */
@Data
public class PetOwnerVO {

    private Long petId;

    private Long ownerId;
}
