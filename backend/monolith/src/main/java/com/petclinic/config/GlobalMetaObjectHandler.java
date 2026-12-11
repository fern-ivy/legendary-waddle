package com.petclinic.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 字段自动填充（全库统一）。
 *
 * <p>微服务时期每个服务各有一个 MetaObjectHandler（Pet/Record/User/Vet 四份，
 * 实现完全一致）。合并成单体后四份同时存在于一个 Spring 容器，导致
 * "expected single matching bean but found 4" 启动失败，因此收敛为这一个。</p>
 *
 * <p>{@code strictInsertFill} 只对实体上确实存在且标注了
 * {@code @TableField(fill = ...)} 的字段生效，所以病历/处方等没有
 * {@code deleted} 字段的实体会被自动跳过，无需再分模块。</p>
 */
@Component
public class GlobalMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        this.strictInsertFill(metaObject, "createdAt", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "deleted", Integer.class, 0);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
    }
}
