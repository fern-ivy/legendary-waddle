<template>
  <div class="login-container">
    <div class="login-box">
      <div class="login-header">
        <h2>医生工作台</h2>
        <p>宠物医疗系统 · 医生端登录</p>
      </div>

      <el-form :model="loginForm" :rules="rules" ref="formRef" label-position="top" size="large">
        <el-form-item label="账号" prop="account">
          <el-input v-model="loginForm.account" placeholder="请输入医生账号" clearable />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" show-password
            @keyup.enter="handleLogin" />
        </el-form-item>
        <el-button type="primary" class="login-btn" :loading="loading" @click="handleLogin">
          登录
        </el-button>
      </el-form>

      <div class="login-tip">提示：请使用角色为「VET」的账号登录</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { http } from '@petclinic/shared'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const formRef = ref<FormInstance>()
const loading = ref(false)

const loginForm = reactive({
  account: '',
  password: ''
})

const rules = reactive<FormRules>({
  account: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
})

// 从主人端跳转过来时，URL 里会带 token + uid（跨端口跳转，localStorage 不共享）
onMounted(async () => {
  const token = route.query.token as string
  const account = route.query.account as string
  const uid = route.query.uid as string
  if (token) {
    authStore.setLoginInfo(token, 't001', account || '')

    // 用 userId 反查医生档案，写入 vetId（Patients/Records 页面依赖它）
    if (uid) {
      try {
        // 显式带 Authorization 头，避免依赖拦截器读取 localStorage 的时序问题
        const vetRes: any = await http.get('/vet/vets', {
          params: { userId: uid, pageNum: 1, pageSize: 10 },
          headers: { Authorization: `Bearer ${token}` }
        })
        const list = vetRes?.data?.records || vetRes?.records || []
        if (list.length > 0) {
          authStore.setVetInfo(list[0].id, list[0].realName || '')
        } else {
          ElMessage.warning('未找到对应的医生档案，请联系管理员')
        }
      } catch (e) {
        console.warn('反查医生档案失败', e)
        ElMessage.error('定位医生档案失败，请重试')
      }
    } else {
      ElMessage.warning('缺少用户标识，可能无法定位医生档案')
    }

    ElMessage.success('已从主人端登录进入医生工作台')
    router.replace('/patients')
  }
})

const handleLogin = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const res: any = await fetch('/api/user/auth/login', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'X-Tenant-ID': 't001'
        },
        body: JSON.stringify({
          username: loginForm.account,
          password: loginForm.password
        })
      })
      const data = await res.json()
      if (data.code !== 0) {
        ElMessage.error(data.message || '登录失败')
        loading.value = false
        return
      }

      const user = data.data.user
      if (user.role !== 'VET') {
        ElMessage.error('该账号不是医生角色，无法登录医生工作台')
        loading.value = false
        return
      }

      authStore.setLoginInfo(data.data.token, 't001', loginForm.account)

      // 通过 userId 反查医生档案，拿到 vetId 和姓名（显式带 token，避免时序问题）
      try {
        const vetRes: any = await http.get('/vet/vets', {
          params: { userId: user.id, pageNum: 1, pageSize: 10 },
          headers: { Authorization: `Bearer ${data.data.token}` }
        })
        const list = vetRes?.data?.records || vetRes?.records || []
        if (list.length > 0) {
          authStore.setVetInfo(list[0].id, list[0].realName || '')
        } else {
          ElMessage.warning('未找到对应的医生档案，请联系管理员')
        }
      } catch (e) {
        console.warn('查询医生档案失败', e)
      }

      ElMessage.success('登录成功')
      router.push('/patients')
    } catch (err) {
      loading.value = false
      ElMessage.error('后端服务未启动或网络错误')
    }
  })
}
</script>

<style scoped>
.login-container {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #304156 0%, #409eff 100%);
}
.login-box {
  width: 380px;
  background: #fff;
  border-radius: 12px;
  padding: 40px 36px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.2);
}
.login-header { text-align: center; margin-bottom: 28px; }
.login-header h2 { color: #303133; margin: 0 0 6px 0; }
.login-header p { color: #909399; font-size: 13px; margin: 0; }
.login-btn { width: 100%; margin-top: 8px; }
.login-tip { text-align: center; color: #c0c4cc; font-size: 12px; margin-top: 20px; }
</style>
