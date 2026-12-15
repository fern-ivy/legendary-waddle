<template>
  <div class="home-welcome">
    <div class="welcome-heading">
      <h1>🏥 {{ hospitalName || '医院' }} · 概览</h1>
      <p>查看本院医生、病例与排班情况</p>
    </div>
    <div class="stats">
      <div class="stat-card">
        <h3>医生总数</h3>
        <p class="num">{{ vetCount }} <span>位</span></p>
      </div>
      <div class="stat-card">
        <h3>负责病例总数</h3>
        <p class="num">{{ caseCount }} <span>例</span></p>
      </div>
      <div class="stat-card">
        <h3>今日出诊医生</h3>
        <p class="num" style="color: #67c23a;">{{ onDutyCount }} <span>位</span></p>
      </div>
      <div class="stat-card">
        <h3>开具处方条目</h3>
        <p class="num">{{ prescriptionCount }} <span>条</span></p>
      </div>
    </div>
    <div class="quick-actions">
      <el-button type="primary" size="large" @click="$router.push('/doctors')">👨‍⚕️ 查看医生管理</el-button>
      <el-button size="large" @click="$router.push('/records')">📁 查看电子病历</el-button>
      <el-button size="large" @click="$router.push('/stock')">📦 查看库存管理</el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { http } from '@petclinic/shared'

const hospitalName = ref<string>('')
const vetCount = ref(0)
const caseCount = ref(0)
const onDutyCount = ref(0)
const prescriptionCount = ref(0)

const loadStats = async () => {
  try {
    const res: any = await http.get('/vet/vets/overview')
    const list: any[] = res?.data ?? res ?? []
    vetCount.value = list.length
    caseCount.value = list.reduce((s, v) => s + (Number(v.caseCount) || 0), 0)
    onDutyCount.value = list.filter(v => v.onDutyToday).length
    prescriptionCount.value = list.reduce((s, v) => s + (Number(v.prescriptionItemCount) || 0), 0)
  } catch (e) { /* ignore */ }
}

onMounted(() => {
  hospitalName.value = localStorage.getItem('hospital_name') || ''
  loadStats()
})
</script>

<style scoped>
.home-welcome { padding: 40px; min-height: 100%; }
.welcome-heading { margin-bottom: 32px; text-align: center; }
h1 { color: #303133; margin: 0 0 8px 0; font-size: 44px; line-height: 1.4; }
.welcome-heading p { color: #909399; margin: 0; font-size: 20px; line-height: 1.5; }
.stats { display: flex; gap: 20px; flex-wrap: wrap; }
.stat-card { background: #fff; padding: 20px; border-radius: 8px; box-shadow: 0 2px 12px 0 rgba(0,0,0,0.05); flex: 1; min-width: 160px; }
.stat-card h3 { color: #606266; font-size: 14px; margin-bottom: 15px; font-weight: normal; }
.num { font-size: 32px; font-weight: bold; color: #2E86C1; margin: 0; }
.num span { font-size: 14px; font-weight: normal; color: #909399; }
.quick-actions { margin-top: 30px; }
</style>
