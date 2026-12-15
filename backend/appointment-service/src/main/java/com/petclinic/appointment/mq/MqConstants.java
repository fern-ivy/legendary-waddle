package com.petclinic.appointment.mq;

/**
 * 消息队列常量：交换机、队列、路由键。
 */
public final class MqConstants {

    /** 延迟交换机（需 rabbitmq_delayed_message_exchange 插件） */
    public static final String DELAYED_EXCHANGE = "appointment.delayed.exchange";

    /** 延迟取消队列 */
    public static final String DELAYED_CANCEL_QUEUE = "appointment.delayed.cancel.queue";

    /** 延迟取消路由键 */
    public static final String DELAYED_CANCEL_ROUTING_KEY = "appointment.cancel";

    /** 延迟消息头 */
    public static final String DELAY_HEADER = "x-delay";

    private MqConstants() {
    }
}
