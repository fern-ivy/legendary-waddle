package com.petclinic.vet.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 医生实体，对应 {@code vets} 表。
 *
 * <p>说明：</p>
 * <ul>
 *   <li>{@code tenant_id} 由 MyBatis-Plus 租户拦截器自动注入；</li>
 *   <li>{@code user_id} 关联 user-service 账号（一个账号对应一个医生档案）；</li>
 *   <li>{@code deleted} 走逻辑删除（@TableLogic）；</li>
 *   <li>{@code created_at / updated_at} 由 MetaObjectHandler 自动填充。</li>
 * </ul>
 */
@Data
@TableName("vet_vets")
public class Vet {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户 ID（行级隔离，拦截器自动填充） */
    private String tenantId;

    /** 关联 user-service 账号 ID */
    private Long userId;

    /** 真实姓名 */
    private String realName;

    /** 职称，如 主任医师 */
    private String title;

    /** 执业资格证号 */
    private String licenseNo;

    /** 所属科室 */
    private String department;

    /** 头像 URL */
    private String avatarUrl;

    /** 逻辑删除标记：0 未删除 1 已删除 */
    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
