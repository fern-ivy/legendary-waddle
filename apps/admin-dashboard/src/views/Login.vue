<template>
  <div class="login-container">
    <div class="login-box">
      <div class="login-header">
        <h2>🛡️ 平台管理端</h2>
        <p>宠物医疗 SaaS · 运营管理登录</p>
      </div>

      <el-form :model="loginForm" :rules="rules" ref="formRef" label-position="top" size="large">
        <el-form-item label="账号" prop="account">
          <el-input v-model="loginForm.account" placeholder="请输入管理员账号" clearable />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" show-password
            @keyup.enter="handleLogin" />
        </el-form-item>
        <el-button type="primary" class="login-btn" :loading="loading" @click="handleLogin">
          登录
        </el-button>
      </el-form>

      <div class="login-tip">提示：请使用角色为「ADMIN」的平台管理员账号登录</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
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

const handleLogin = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const res = await fetch('/api/user/auth/login', {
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
      if (user.role !== 'ADMIN') {
        ElMessage.error('该账号不是管理员角色，无法登录管理端')
        loading.value = false
        return
      }

      authStore.setLoginInfo(data.data.token, 't001', loginForm.account, user.realName || '')
      ElMessage.success('登录成功')
      router.push('/dashboard')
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
  background: linear-gradient(135deg, #091021 0%, #0a2540 100%);
}
.login-box {
  width: 380px;
  background: #fff;
  border-radius: 12px;
  padding: 40px 36px;
  box-shadow: 0 8px 30px rgba(0, 0, 0, 0.4);
}
.login-header { text-align: center; margin-bottom: 28px; }
.login-header h2 { color: #303133; margin: 0 0 6px 0; }
.login-header p { color: #909399; font-size: 13px; margin: 0; }
.login-btn { width: 100%; margin-top: 8px; }
.login-tip { text-align: center; color: #c0c4cc; font-size: 12px; margin-top: 20px; }
</style>
