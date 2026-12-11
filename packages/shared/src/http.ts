// import axios from 'axios';
// import { refreshToken } from './auth';

// const http = axios.create({
//     baseURL: '/api',
//     timeout: 10000,
// });

// http.interceptors.request.use((config) => {
//     const token = localStorage.getItem('access_token');
//     const tenantId = localStorage.getItem('tenant_id') || 'hospital_a';

//     if (token) config.headers.Authorization = `Bearer ${token}`;
//     if (tenantId) config.headers['X-Tenant-ID'] = tenantId;

//     return config;
// });

import axios from 'axios';

const http = axios.create({
    baseURL: '/api',
    timeout: 10000,
});

http.interceptors.request.use((config) => {
    // 直接从 localStorage 取，避免因为循环依赖导致 Pinia 还没初始化
    const token = localStorage.getItem('access_token');
    const tenantId = localStorage.getItem('tenant_id') || 't001';

    if (token) config.headers.Authorization = `Bearer ${token}`;
    if (tenantId) config.headers['X-Tenant-ID'] = tenantId;

    return config;
});

http.interceptors.response.use(
    (res) => res.data,
    (err) => {
        const status = err.response?.status;
        if (status === 401) {
            // 后端没有 refresh 接口（token 有效期 2 小时），这里直接清登录态回登录页。
            // 若继续用假 token 重试，会 401 → 刷新 → 再 401 死循环，页面直接卡住。
            localStorage.removeItem('access_token');
            const base = (import.meta.env.BASE_URL || '/').replace(/\/$/, '');
            if (!location.pathname.endsWith('/login')) {
                location.href = `${base}/login`;
            }
        }
        if (status === 409) {
            console.warn('409 冲突：可能是号源已满');
        }
        return Promise.reject(err);
    }
);

export default http;