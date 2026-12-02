package com.petclinic.appointment.config;

import com.petclinic.appointment.mq.MqConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.CustomExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * RabbitMQ 延迟队列配置。
 *
 * <p>使用 {@code x-delayed-message} 插件，比 TTL + 死信更直观。
 * 消息体用 JSON 序列化（跨版本/类加载器稳定），消费时再查 DB 状态（幂等）。</p>
 */
@Configuration
public class RabbitConfig {

    @Bean
    public CustomExchange delayedExchange() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-delayed-type", "direct");
        return new CustomExchange(MqConstants.DELAYED_EXCHANGE, "x-delayed-message", true, false, args);
    }

    @Bean
    public Queue delayedCancelQueue() {
        return new Queue(MqConstants.DELAYED_CANCEL_QUEUE, true);
    }

    @Bean
    public Binding delayedCancelBinding() {
        return BindingBuilder.bind(delayedCancelQueue())
                .to(delayedExchange())
                .with(MqConstants.DELAYED_CANCEL_ROUTING_KEY)
                .noargs();
    }

    /** JSON 消息转换器：发布与消费统一，避免 Java 序列化的类加载器/版本问题 */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /** RabbitTemplate 显式使用 JSON 转换器 */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }
}
