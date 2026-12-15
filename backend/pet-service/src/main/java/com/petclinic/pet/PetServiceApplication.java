package com.petclinic.pet;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 宠物服务启动类。
 */
@SpringBootApplication(scanBasePackages = "com.petclinic")
@EnableDiscoveryClient
@MapperScan("com.petclinic.pet.mapper")
public class PetServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PetServiceApplication.class, args);
    }
}
