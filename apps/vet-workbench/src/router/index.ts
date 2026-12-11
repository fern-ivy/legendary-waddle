import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
    history: createWebHistory(import.meta.env.BASE_URL),
    routes: [
        // 新增：访问根路径时，默认重定向到首页
        { path: '/', redirect: '/home' },
        { path: '/login', component: () => import('../views/Login.vue'), meta: { public: true } },
        { path: '/home', component: () => import('../views/Home.vue') },
        { path: '/patients', component: () => import('../views/Patients.vue') },
        { path: '/workbench', component: () => import('../views/workbench.vue') },
        { path: '/records', component: () => import('../views/Records.vue') },
    ],
})

// 登录守卫：未登录跳转登录页
router.beforeEach((to, _from, next) => {
    const token = localStorage.getItem('access_token')
    if (to.meta.public) {
        next()
        return
    }
    if (!token) {
        next('/login')
        return
    }
    next()
})

export default router
