package com.petclinic.pet.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 宠物档案实体，对应 {@code pets} 表。
 *
 * <p>说明：</p>
 * <ul>
 *   <li>{@code tenant_id} 由 MyBatis-Plus 租户拦截器自动注入，无需手动 set；</li>
 *   <li>{@code owner_id} 由业务层从 {@code TenantContext.userId()} 取，不信任前端；</li>
 *   <li>{@code deleted} 走逻辑删除（@TableLogic）；</li>
 *   <li>{@code created_at / updated_at} 由 MetaObjectHandler 自动填充。</li>
 * </ul>
 */
@Data
@TableName("pet_pets")
public class Pet {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户 ID（行级隔离，拦截器自动填充） */
    private String tenantId;

    /** 主人 ID（当前登录用户，不信任前端传入） */
    private Long ownerId;

    /** 宠物名 */
    private String name;

    /** 物种：犬/猫/其他 */
    private String species;

    /** 品种 */
    private String breed;

    /** 性别：M/F */
    private String gender;

    /** 出生日期 */
    private LocalDate birthDate;

    /** 体重（kg） */
    private BigDecimal weightKg;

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
