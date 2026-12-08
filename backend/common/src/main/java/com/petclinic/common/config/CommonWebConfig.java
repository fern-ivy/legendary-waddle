package com.petclinic.common.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.petclinic.common.security.RoleAuthInterceptor;
import com.petclinic.common.tenant.PetClinicTenantLineHandler;
import com.petclinic.common.tenant.TenantContextInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 业务服务公共配置：租户上下文拦截器 + MyBatis-Plus 插件（租户、分页、乐观锁）。
 */
@Configuration
public class CommonWebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 1. 重建租户上下文（必须先于角色鉴权执行）
        registry.addInterceptor(new TenantContextInterceptor()).addPathPatterns("/**");
        // 2. 角色鉴权（@RequireRole）
        registry.addInterceptor(new RoleAuthInterceptor()).addPathPatterns("/**");
    }

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 1. 租户行级隔离
        interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(new PetClinicTenantLineHandler()));
        // 2. 分页
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(500L);
        interceptor.addInnerInterceptor(pagination);
        // 3. 乐观锁（配合 @Version 字段，防超卖兜底）
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        return interceptor;
    }
}
