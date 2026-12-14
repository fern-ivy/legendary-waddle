package com.petclinic.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 模块路由前缀配置：把微服务时期由 Gateway 承担的路由职责收进单体。
 *
 * <p>微服务时期前端统一请求 {@code /api/{module}/**}，Gateway 用
 * {@code StripPrefix=2} 去掉前缀后转发给对应服务，因此各服务控制器里写的是
 * {@code /auth/login}、{@code /pets} 这类去掉模块段的路径。</p>
 *
 * <p>单体化后不再有 Gateway，这里按「控制器所在包」自动补回
 * {@code /api/{module}} 前缀，让对外接口路径与微服务版<b>完全一致</b>，
 * 前端无需改动请求地址。</p>
 */
@Configuration
public class ModuleApiPrefixConfig implements WebMvcConfigurer {

    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.addPathPrefix("/api/user",
                c -> c.getPackageName().startsWith("com.petclinic.user.controller"));
        configurer.addPathPrefix("/api/pet",
                c -> c.getPackageName().startsWith("com.petclinic.pet.controller"));
        configurer.addPathPrefix("/api/vet",
                c -> c.getPackageName().startsWith("com.petclinic.vet.controller"));
        configurer.addPathPrefix("/api/appointment",
                c -> c.getPackageName().startsWith("com.petclinic.appointment.controller"));
        configurer.addPathPrefix("/api/record",
                c -> c.getPackageName().startsWith("com.petclinic.record.controller"));
        configurer.addPathPrefix("/api/pharmacy",
                c -> c.getPackageName().startsWith("com.petclinic.pharmacy.controller"));
    }
}
