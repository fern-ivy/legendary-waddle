package com.petclinic.user.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体，对应 {@code users} 表。
 *
 * <p>说明：</p>
 * <ul>
 *   <li>{@code tenant_id} 由 MyBatis-Plus 租户拦截器自动注入，无需手动 set；</li>
 *   <li>{@code deleted} 走逻辑删除（@TableLogic），删除操作自动转为 UPDATE；</li>
 *   <li>{@code created_at / updated_at} 由数据库默认值维护，插入时不显式赋值。</li>
 * </ul>
 */
@Data
@TableName("user_users")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户 ID（行级隔离，拦截器自动填充） */
    private String tenantId;

    /** 登录名（租户内唯一） */
    private String username;

    /** 密码哈希（BCrypt），接口层永不下发 */
    private String passwordHash;

    /** 手机号（脱敏存储） */
    private String phone;

    /** 真实姓名 */
    private String realName;

    /** 角色：ADMIN / VET / OWNER */
    private String role;

    /** 状态：1 启用 0 禁用 */
    private Integer status;

    /** 逻辑删除标记：0 未删除 1 已删除 */
    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
