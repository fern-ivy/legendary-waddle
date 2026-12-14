package com.petclinic.user.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户管理列表行：主人账号 + 名下宠物简况。
 */
@Data
public class AdminUserVO {

    private Long id;
    private String username;
    private String realName;
    private String phone;
    private Integer status;
    private LocalDateTime createdAt;

    /** 名下宠物（按注册时间倒序） */
    private List<PetBrief> pets;

    @Data
    public static class PetBrief {
        private Long id;
        private String name;
        private String species;
        private String gender;
    }
}
