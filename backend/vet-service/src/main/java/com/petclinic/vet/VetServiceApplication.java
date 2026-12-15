package com.petclinic.vet;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 兽医服务启动类。
 */
@SpringBootApplication(scanBasePackages = "com.petclinic")
@EnableDiscoveryClient
@MapperScan("com.petclinic.vet.mapper")
public class VetServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(VetServiceApplication.class, args);
    }
}
