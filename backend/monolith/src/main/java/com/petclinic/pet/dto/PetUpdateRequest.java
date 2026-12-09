package com.petclinic.pet.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 更新宠物请求。仅允许更新可变档案字段，物种/主人不可变更。
 */
@Data
public class PetUpdateRequest {

    @Size(max = 64, message = "宠物名过长")
    private String name;

    @Size(max = 64, message = "品种过长")
    private String breed;

    @Pattern(regexp = "^$|^(M|F)$", message = "性别只能是 M/F")
    private String gender;

    private LocalDate birthDate;

    private BigDecimal weightKg;

    @Size(max = 500000, message = "头像数据过长")
    private String avatarUrl;
}
