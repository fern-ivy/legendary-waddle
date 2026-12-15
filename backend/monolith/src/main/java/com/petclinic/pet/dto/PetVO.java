package com.petclinic.pet.dto;

import com.petclinic.pet.entity.Pet;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 宠物档案视图对象。
 *
 * <p>不含 {@code tenantId}（前端无感知）；{@code ownerId} 保留用于前端展示归属。</p>
 */
@Data
public class PetVO {

    private Long id;
    private Long ownerId;
    /** 主人显示名（真实姓名，无则用户名） */
    private String ownerName;
    private String name;
    private String species;
    private String breed;
    private String gender;
    private LocalDate birthDate;
    private BigDecimal weightKg;
    private String avatarUrl;
    private LocalDateTime createdAt;

    public static PetVO from(Pet pet) {
        PetVO vo = new PetVO();
        vo.setId(pet.getId());
        vo.setOwnerId(pet.getOwnerId());
        vo.setName(pet.getName());
        vo.setSpecies(pet.getSpecies());
        vo.setBreed(pet.getBreed());
        vo.setGender(pet.getGender());
        vo.setBirthDate(pet.getBirthDate());
        vo.setWeightKg(pet.getWeightKg());
        vo.setAvatarUrl(pet.getAvatarUrl());
        vo.setCreatedAt(pet.getCreatedAt());
        return vo;
    }
}
