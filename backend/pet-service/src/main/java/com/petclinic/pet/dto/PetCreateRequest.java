package com.petclinic.pet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 创建宠物请求。主人 ID 由后端从登录态取，不信任前端传入。
 */
@Data
public class PetCreateRequest {

    @NotBlank(message = "宠物名不能为空")
    @Size(max = 64, message = "宠物名过长")
    private String name;

    @NotBlank(message = "物种不能为空")
    @Pattern(regexp = "^(犬|猫|其他)$", message = "物种只能是 犬/猫/其他")
    private String species;

    @Size(max = 64, message = "品种过长")
    private String breed;

    @Pattern(regexp = "^$|^(M|F)$", message = "性别只能是 M/F")
    private String gender;

    private LocalDate birthDate;

    private BigDecimal weightKg;

    @Size(max = 255, message = "头像 URL 过长")
    private String avatarUrl;
}
