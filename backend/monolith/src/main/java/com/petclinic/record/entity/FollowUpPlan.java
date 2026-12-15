package com.petclinic.record.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 随访计划实体，对应 {@code follow_up_plans} 表。
 *
 * <p>随访计划由医生在接诊时开具（复诊提醒 / 疫苗接种 / 复查计划），
 * 主人端查看并标记完成。{@code tenant_id} 由租户拦截器自动注入。</p>
 */
@Data
@TableName("record_follow_up_plans")
public class FollowUpPlan {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 租户 ID（行级隔离，拦截器自动填充） */
    private String tenantId;

    /** 关联病历 ID（可空） */
    private Long recordId;

    /** 宠物 ID */
    private Long petId;

    /** 医生 ID */
    private Long vetId;

    /** 计划类型：REVISIT 复诊 / VACCINE 接种 / REVIEW 复查 */
    private String type;

    /** 计划标题 */
    private String title;

    /** 计划说明 */
    private String content;

    /** 计划日期 */
    private LocalDate plannedDate;

    /** 状态：PENDING 待执行 / DONE 已完成 / CANCELLED 已取消 */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
