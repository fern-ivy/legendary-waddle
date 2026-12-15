package com.petclinic.record.client;

import com.petclinic.common.tenant.AuthHeaders;
import com.petclinic.common.tenant.TenantContext;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.stereotype.Component;

/**
 * Feign 请求拦截器：把当前租户上下文透传给下游服务。
 *
 * <p>服务间调用时，下游（如 pet-service）的租户拦截器依赖 {@code X-Tenant-ID}
 * 头做行级隔离。这里从 {@link TenantContext} 取当前租户 ID 透传，避免跨租户。</p>
 */
@Component
public class TenantFeignInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        String tenantId = TenantContext.tenantId();
        if (tenantId != null) {
            template.header(AuthHeaders.TENANT_ID, tenantId);
        }
    }
}
