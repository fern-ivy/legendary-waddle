package com.petclinic.vet.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 更新医生请求。仅允许更新可变字段；账号关联（userId）创建后不可变更。
 */
@Data
public class VetUpdateRequest {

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

    /** 专长列表，传 null 表示不修改，传空列表表示清空 */
    private List<@Size(max = 64, message = "专长过长") String> specialties;
}
