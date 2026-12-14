package com.petclinic.vet.dto;

import com.petclinic.vet.entity.Vet;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 医生视图对象，含专长列表。
 */
@Data
public class VetVO {

    private Long id;
    private Long userId;
    private String realName;
    private String title;
    private String licenseNo;
    private String department;
    private String avatarUrl;
    private List<String> specialties;
    private LocalDateTime createdAt;

    public static VetVO from(Vet vet) {
        VetVO vo = new VetVO();
        vo.setId(vet.getId());
        vo.setUserId(vet.getUserId());
        vo.setRealName(vet.getRealName());
        vo.setTitle(vet.getTitle());
        vo.setLicenseNo(vet.getLicenseNo());
        vo.setDepartment(vet.getDepartment());
        vo.setAvatarUrl(vet.getAvatarUrl());
        vo.setCreatedAt(vet.getCreatedAt());
        return vo;
    }
}
