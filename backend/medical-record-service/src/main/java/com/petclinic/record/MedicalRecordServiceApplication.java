package com.petclinic.record;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 病历服务启动类。
 */
@SpringBootApplication(scanBasePackages = "com.petclinic")
@EnableDiscoveryClient
@MapperScan("com.petclinic.record.mapper")
public class MedicalRecordServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MedicalRecordServiceApplication.class, args);
    }
}
