import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
    history: createWebHistory(import.meta.env.BASE_URL),
    routes: [
        { path: '/', redirect: '/dashboard' },
        { path: '/login', component: () => import('../views/Login.vue') },
        { path: '/dashboard', component: () => import('../views/Dashboard.vue') },
        { path: '/tenants', component: () => import('../views/Tenants.vue') },
        { path: '/audit', component: () => import('../views/Audit.vue') },
    ],
})

// 路由守卫：未登录跳转登录页
router.beforeEach((to, _from, next) => {
    const token = localStorage.getItem('access_token')
    if (to.path !== '/login' && !token) {
        next('/login')
    } else {
        next()
    }
})

export default router
