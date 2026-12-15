package com.petclinic.vet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 创建医生请求。专长为可选项，创建时一并写入 {@code vet_specialties}。
 */
@Data
public class VetCreateRequest {

    @NotNull(message = "关联账号不能为空")
    private Long userId;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 64, message = "姓名过长")
    private String realName;

    @Size(max = 64, message = "职称过长")
    private String title;

    @Size(max = 64, message = "执业证号过长")
    private String licenseNo;

    @Size(max = 32, message = "科室名过长")
    private String department;

    @Size(max = 255, message = "头像 URL 过长")
    private String avatarUrl;

    /** 专长列表，可为空 */
    private List<@Size(max = 64, message = "专长过长") String> specialties;
}
