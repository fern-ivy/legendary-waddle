import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
    history: createWebHistory(import.meta.env.BASE_URL),
    routes: [
        // 访问根路径时，默认重定向到首页
        { path: '/', redirect: '/home' },
        { path: '/login', component: () => import('../views/Login.vue') },
        { path: '/home', component: () => import('../views/Home.vue') },
        { path: '/analytics', component: () => import('../views/Analytics.vue') },
        { path: '/records', component: () => import('../views/Records.vue') },
        { path: '/doctors', component: () => import('../views/Doctors.vue') },
        { path: '/drugs', component: () => import('../views/Drugs.vue') },
        { path: '/stock', component: () => import('../views/Stock.vue') },
        { path: '/patients', component: () => import('../views/Patients.vue') },
        { path: '/pets', component: () => import('../views/PetManage.vue') },
        { path: '/users', component: () => import('../views/UserManage.vue') },
        { path: '/workbench', component: () => import('../views/workbench.vue') },
    ],
})

// 固定医院账号（单医院模式：医院端不提供登录/注册，打开即用固定账号自动登录）
const HOSPITAL_ACCOUNT = import.meta.env.VITE_HOSPITAL_ACCOUNT || 'hospital1'
const HOSPITAL_PASSWORD = import.meta.env.VITE_HOSPITAL_PASSWORD || '123456'

let autoLoginPromise: Promise<boolean> | null = null

/** 用固定医院账号自动登录，成功返回 true（token 已写入 localStorage） */
const autoLogin = async (): Promise<boolean> => {
    if (!autoLoginPromise) {
        autoLoginPromise = (async () => {
            try {
                const res = await fetch('/api/user/auth/login', {
                    method: 'POST',
                    headers: {
                        'Content-Type': 'application/json',
                        'X-Tenant-ID': 't001',
                    },
                    body: JSON.stringify({
                        username: HOSPITAL_ACCOUNT,
                        password: HOSPITAL_PASSWORD,
                    }),
                })
                const data = await res.json()
                if (data.code !== 0) return false
                localStorage.setItem('access_token', data.data.token)
                localStorage.setItem('tenant_id', 't001')
                localStorage.setItem('user_account', HOSPITAL_ACCOUNT)
                localStorage.setItem('hospital_name', data.data.user?.realName || HOSPITAL_ACCOUNT)
                return true
            } catch (e) {
                return false
            }
        })()
    }
    return autoLoginPromise
        .then((ok) => {
            // 失败不缓存：后端恢复后下一次导航要能重试自动登录
            if (!ok) autoLoginPromise = null
            return ok
        })
}

// 登录守卫：无 token 时用固定医院账号自动登录
router.beforeEach(async (to, _from, next) => {
    // 登录页是兜底页（后端不可用 / 401 时才会落到这里）。
    // 若此时自动登录能成功（后端已恢复），直接跳回首页，避免停在登录页；
    // 仍失败才放行停留在登录页，让用户手动登录。
    if (to.path === '/login') {
        if (await autoLogin()) {
            next('/home')
            return
        }
        next()
        return
    }
    const token = localStorage.getItem('access_token')
    if (token) {
        next()
        return
    }
    const ok = await autoLogin()
    if (ok) {
        next()
        return
    }
    // 自动登录失败（后端未启动等），放行到登录页让用户手动登录，而不是停在空白页
    next('/login')
})

export default router
