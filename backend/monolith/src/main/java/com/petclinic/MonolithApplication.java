package com.petclinic;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 宠物医疗系统 · 单体应用启动类。
 *
 * <p>由原微服务架构（user/pet/vet/appointment/medical-record 5 服务 + gateway）
 * 合并而来。所有模块统一扫描 {@code com.petclinic} 包，共享单数据源、单端口。</p>
 *
 * <p>移除的微服务能力：</p>
 * <ul>
 *   <li>Nacos 服务注册/发现（单体无需服务发现）；</li>
 *   <li>OpenFeign 跨服务调用（改为本地方法调用）；</li>
 *   <li>Gateway 网关（单体直接对外暴露接口，前端 /api 直连本服务）。</li>
 * </ul>
 */
@SpringBootApplication(scanBasePackages = "com.petclinic")
@MapperScan("com.petclinic.**.mapper")
@EnableScheduling
public class MonolithApplication {

    public static void main(String[] args) {
        SpringApplication.run(MonolithApplication.class, args);
    }
}
