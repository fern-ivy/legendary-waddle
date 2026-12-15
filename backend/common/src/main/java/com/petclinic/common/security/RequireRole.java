package com.petclinic.common.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 声明接口所需角色（轻量级鉴权注解）。
 *
 * <p>配合 {@link RoleAuthInterceptor} 使用：标注在 Controller 类或方法上，
 * 请求到达时校验 {@code TenantContext} 中的角色集合是否包含指定角色，不含则返回 403。</p>
 *
 * <p>区别于 Spring Security 的 {@code @PreAuthorize}：本注解不引入任何安全框架依赖，
 * 直接复用网关透传的角色信息（{@code X-User-Roles}），保持架构轻量。</p>
 *
 * <p>支持 {@link #any()} 匹配（满足任一角色即可），与 {@link #value()} 同时给出时取并集。</p>
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    /** 必须同时满足的角色（暂用于单角色场景） */
    String[] value() default {};

    /** 满足其一即可的角色（多角色场景推荐用这个） */
    String[] any() default {};
}
