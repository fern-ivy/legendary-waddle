<template>
  <div class="home-welcome">
    <h1>👋 欢迎回来，{{ authStore.vetName || '医生' }}</h1>
    <p>祝您接诊顺利！</p>
    <div class="stats">
      <div class="stat-card">
        <h3>待接诊</h3>
        <p class="num" style="color: #e6a23c;">{{ pendingCount }} <span>位</span></p>
      </div>
      <div class="stat-card">
        <h3>已归档病历</h3>
        <p class="num">{{ recordCount }} <span>份</span></p>
      </div>
    </div>
    <div class="quick-actions">
      <el-button type="primary" size="large" @click="$router.push('/patients')">📋 查看待接诊患者</el-button>
      <el-button size="large" @click="$router.push('/records')">📁 查看电子病历</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { http } from '@petclinic/shared'
import { useAuthStore } from '../stores/auth'

const authStore = useAuthStore()
const pendingCount = ref(0)
const recordCount = ref(0)

const loadStats = async () => {
  if (!authStore.vetId) return
  try {
    const pendingRes: any = await http.get('/appointment/appointments/vet/pending', {
      params: { vetId: authStore.vetId, pageNum: 1, pageSize: 1 }
    })
    pendingCount.value = pendingRes?.data?.total ?? 0
  } catch (e) { /* ignore */ }

  try {
    const recordRes: any = await http.get('/record/records', {
      params: { vetId: authStore.vetId, pageNum: 1, pageSize: 1 }
    })
    recordCount.value = recordRes?.data?.total ?? 0
  } catch (e) { /* ignore */ }
}

onMounted(loadStats)
</script>

<style scoped>
.home-welcome { padding: 40px; }
h1 { color: #303133; margin-bottom: 10px; }
p { color: #909399; margin-bottom: 30px; }
.stats { display: flex; gap: 20px; }
.stat-card { background: #fff; padding: 20px; border-radius: 8px; box-shadow: 0 2px 12px 0 rgba(0,0,0,0.05); flex: 1; }
.stat-card h3 { color: #606266; font-size: 14px; margin-bottom: 15px; font-weight: normal; }
.num { font-size: 32px; font-weight: bold; color: #409eff; margin: 0; }
.num span { font-size: 14px; font-weight: normal; color: #909399; }
.quick-actions { margin-top: 30px; }
</style>
