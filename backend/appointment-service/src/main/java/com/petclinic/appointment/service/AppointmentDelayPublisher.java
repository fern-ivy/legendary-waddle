package com.petclinic.appointment.service;

import com.petclinic.appointment.mq.DelayedCancelMessage;
import com.petclinic.appointment.mq.MqConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 预约延迟消息发布器：下单后延迟 N 分钟发送取消检查消息。
 */
@Component
@RequiredArgsConstructor
public class AppointmentDelayPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${petclinic.appointment.pay-timeout-minutes:15}")
    private double payTimeoutMinutes;

    /**
     * 发布延迟取消消息，消息体携带 appointmentId + tenantId。
     */
    public void publishDelayedCancel(Long appointmentId, String tenantId) {
        long delayMillis = (long) (payTimeoutMinutes * 60 * 1000);
        DelayedCancelMessage payload = new DelayedCancelMessage(appointmentId, tenantId);
        rabbitTemplate.convertAndSend(
                MqConstants.DELAYED_EXCHANGE,
                MqConstants.DELAYED_CANCEL_ROUTING_KEY,
                payload,
                message -> {
                    MessageProperties props = message.getMessageProperties();
                    props.setHeader(MqConstants.DELAY_HEADER, delayMillis);
                    return message;
                });
    }
}
