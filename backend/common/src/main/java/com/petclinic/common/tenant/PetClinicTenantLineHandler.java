package com.petclinic.common.tenant;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.StringValue;

/**
 * MyBatis-Plus 租户拦截器（行级隔离）。
 *
 * <p>自动在所有带 {@code tenant_id} 列的查询/写入语句中追加
 * {@code WHERE tenant_id = '当前租户'}，业务代码无感知。</p>
 *
 * <p>低敏感数据（字典、公告等）走行级隔离；高敏感数据（病历）走 schema 级隔离，
 * 由 medical-record-service 单独实现。</p>
 */
public class PetClinicTenantLineHandler implements TenantLineHandler {

    @Override
    public Expression getTenantId() {
        String tenantId = TenantContext.tenantId();
        if (tenantId == null) {
            // 未登录/无租户时返回一个不可能命中的哨兵值，保证查询为空而非全表泄露
            return new StringValue("__no_tenant__");
        }
        return new StringValue(tenantId);
    }

    @Override
    public String getTenantIdColumn() {
        return "tenant_id";
    }

    @Override
    public boolean ignoreTable(String tableName) {
        // 无租户概念的表：字典、审计日志等按需放行（此处默认全隔离）
        return false;
    }
}
