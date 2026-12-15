package com.petclinic.appointment.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 延迟取消消息体：预约单 ID + 租户 ID。
 *
 * <p>MQ 消费者不在 HTTP 链路，ThreadLocal 不会自动带过去（落地方案 2.3 坑 1），
 * 因此消息里必须携带 tenantId，消费者据此重建 {@code TenantContext}，否则
 * MyBatis-Plus 租户拦截器会因缺少租户上下文而查不到数据。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DelayedCancelMessage implements Serializable {

    private Long appointmentId;
    private String tenantId;
}
