package com.petclinic.appointment;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 预约服务启动类。
 *
 * <p>本服务是「防超卖」核心，承载 Redis Lua 扣减 + MySQL 乐观锁 + 唯一索引三层防护。</p>
 */
@SpringBootApplication(scanBasePackages = "com.petclinic")
@EnableDiscoveryClient
@MapperScan("com.petclinic.appointment.mapper")
public class AppointmentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AppointmentServiceApplication.class, args);
    }
}
