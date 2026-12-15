<template>
  <div class="followup-page">
    <div class="header">
      <h1>📅 复诊随访计划</h1>
      <p class="sub-title">医生为您制定的复诊提醒、疫苗接种与复查计划</p>
    </div>

    <!-- 状态筛选 -->
    <div class="filter-bar">
      <el-radio-group v-model="statusFilter" @change="fetchFollowUps">
        <el-radio-button label="PENDING">待执行</el-radio-button>
        <el-radio-button label="DONE">已完成</el-radio-button>
        <el-radio-button label="ALL">全部</el-radio-button>
      </el-radio-group>
    </div>

    <!-- 过期 / 临期提醒横幅 -->
    <el-alert v-if="overdueCount > 0" type="error" :closable="false" show-icon class="remind-alert"
      :title="`您有 ${overdueCount} 项复诊计划时间已过，请尽快安排就诊`" />
    <el-alert v-if="soonCount > 0" type="warning" :closable="false" show-icon class="remind-alert"
      :title="`您有 ${soonCount} 项复诊计划将在 3 天内到期，请提前约号`" />

    <!-- 计划列表 -->
    <div v-loading="loading" class="plan-list">
      <el-empty v-if="!loading && plans.length === 0" description="暂无随访计划" />

      <el-card v-for="p in plans" :key="p.id" class="plan-card"
        :class="{ done: p.status === 'DONE', urgent: dueInfo(p)?.kind === 'overdue' || dueInfo(p)?.kind === 'today' }"
        shadow="hover">
        <div class="plan-header">
          <div class="plan-left">
            <el-tag :type="typeTag(p.type)" size="small" effect="dark">{{ typeText(p.type) }}</el-tag>
            <span class="plan-title">{{ p.title }}</span>
          </div>
          <div class="plan-right">
            <el-tag v-if="dueInfo(p)" :type="dueInfo(p)!.tag" size="small" effect="dark" class="due-tag">
              {{ dueInfo(p)!.text }}
            </el-tag>
            <el-tag v-if="p.status === 'PENDING'" type="warning" size="small">待执行</el-tag>
            <el-tag v-else-if="p.status === 'DONE'" type="success" size="small">已完成</el-tag>
            <el-tag v-else type="info" size="small">已取消</el-tag>
          </div>
        </div>

        <div class="plan-meta">
          <span>🐾 {{ p.petName || petName(p.petId) }}</span>
          <span>🩺 {{ p.vetName || vetName(p.vetId) }}</span>
          <span class="date">📆 {{ p.plannedDate }}</span>
        </div>

        <div class="plan-content" v-if="p.content">{{ p.content }}</div>

        <div class="plan-actions" v-if="p.status === 'PENDING'">
          <el-button size="small" type="primary" plain @click="goBooking(p)">去约号</el-button>
          <el-button size="small" type="primary" :loading="completingId === p.id" @click="completePlan(p)">标记完成</el-button>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '@petclinic/shared'

const router = useRouter()
const pets = ref<any[]>([])
const vetMap = ref<Record<number, any>>({})
const plans = ref<any[]>([])
const statusFilter = ref('PENDING')
const loading = ref(false)
const completingId = ref<number | null>(null)

const typeText = (t: string) => {
  const map: Record<string, string> = { REVISIT: '复诊', VACCINE: '疫苗接种', REVIEW: '复查' }
  return map[t] || t
}

const typeTag = (t: string) => {
  const map: Record<string, string> = { REVISIT: 'primary', VACCINE: 'success', REVIEW: 'warning' }
  return map[t] || 'info'
}

const petName = (petId: number) => pets.value.find((p) => p.id === petId)?.name || `宠物 #${petId}`
const vetName = (vetId: number) => vetMap.value[vetId]?.realName || `医生 #${vetId}`

/* ---------------- 过期 / 临期提醒 ---------------- */
const dayDiff = (dateStr: string) => {
  if (!dateStr) return 999
  const d = new Date(String(dateStr).substring(0, 10) + 'T00:00:00')
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return Math.round((d.getTime() - today.getTime()) / 86400000)
}

/** 仅对待执行计划判断：过期 / 今天 / 3 天内临期 */
const dueInfo = (p: any): { kind: 'overdue' | 'today' | 'soon'; text: string; tag: 'danger' | 'warning' } | null => {
  if (p.status !== 'PENDING') return null
  const diff = dayDiff(p.plannedDate)
  if (diff < 0) return { kind: 'overdue', text: `复诊时间已过 ${-diff} 天`, tag: 'danger' }
  if (diff === 0) return { kind: 'today', text: '今天复诊', tag: 'danger' }
  if (diff <= 3) return { kind: 'soon', text: `${diff} 天后复诊`, tag: 'warning' }
  return null
}

const overdueCount = computed(() => plans.value.filter((p) => dueInfo(p)?.kind === 'overdue').length)
const soonCount = computed(() => plans.value.filter((p) => ['today', 'soon'].includes(dueInfo(p)?.kind || '')).length)

/** 跳转预约页：带上复诊医生和宠物，进入后直接定位，无需再选 */
const goBooking = (p: any) => {
  router.push({
    path: '/home/booking',
    query: { vetId: String(p.vetId), petId: String(p.petId) },
  })
}

const fetchPets = async () => {
  try {
    const res: any = await http.get('/pet/pets', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code === 0) pets.value = res.data?.records || []
  } catch (e) {
    console.warn('宠物列表加载失败', e)
  }
}

const fetchVets = async () => {
  try {
    const res: any = await http.get('/vet/vets', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code === 0) {
      const map: Record<number, any> = {}
      ;(res.data?.records || []).forEach((v: any) => (map[v.id] = v))
      vetMap.value = map
    }
  } catch (e) {
    console.warn('医生列表加载失败', e)
  }
}

const fetchFollowUps = async () => {
  loading.value = true
  try {
    const params: any = { pageNum: 1, pageSize: 100 }
    if (statusFilter.value !== 'ALL') params.status = statusFilter.value
    const res: any = await http.get('/record/follow-ups', { params })
    if (res.code === 0) {
      plans.value = res.data?.records || []
    } else {
      ElMessage.error(res.message || '随访计划加载失败')
      plans.value = []
    }
  } catch (e) {
    ElMessage.error('随访计划加载失败，后端服务未启动')
    plans.value = []
  } finally {
    loading.value = false
  }
}

const completePlan = async (p: any) => {
  await ElMessageBox.confirm(`确认已为「${p.title}」完成随访吗？`, '标记完成', {
    confirmButtonText: '确认完成',
    cancelButtonText: '取消',
    type: 'success',
  }).catch(() => Promise.reject())

  completingId.value = p.id
  try {
    await http.put(`/record/follow-ups/${p.id}`, { status: 'DONE' })
    ElMessage.success('已标记完成')
    fetchFollowUps()
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  } finally {
    completingId.value = null
  }
}

onMounted(() => {
  fetchPets()
  fetchVets()
  fetchFollowUps()
})
</script>

<style scoped>
.followup-page { padding: 30px 40px; max-width: 900px; margin: 0 auto; }
.header { margin-bottom: 20px; }
.header h1 { font-size: 26px; color: #303133; margin: 0 0 6px 0; }
.sub-title { color: #909399; font-size: 14px; margin: 0; }

.filter-bar { margin-bottom: 20px; }

.plan-list { display: flex; flex-direction: column; gap: 16px; min-height: 200px; }
.remind-alert { margin-bottom: 16px; border-radius: 8px; }
.plan-card { border-radius: 12px; border-left: 4px solid #2E86C1; }
.plan-card.done { opacity: 0.65; border-left-color: #67c23a; }
.plan-card.urgent { border-left-color: #f56c6c; }
.plan-card.urgent .plan-title { color: #f56c6c; }
.due-tag { margin-right: 8px; }

.plan-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.plan-left { display: flex; align-items: center; gap: 10px; }
.plan-title { font-size: 16px; font-weight: 600; color: #303133; }
.plan-right { display: flex; align-items: center; }

.plan-meta { display: flex; gap: 20px; color: #606266; font-size: 13px; margin-bottom: 10px; }
.plan-meta .date { color: #e6a23c; font-weight: 500; }

.plan-content { font-size: 14px; color: #606266; line-height: 1.7; background: #E8F8F2; border-radius: 6px; padding: 10px 12px; }

.plan-actions { margin-top: 12px; display: flex; justify-content: flex-end; }
</style>
