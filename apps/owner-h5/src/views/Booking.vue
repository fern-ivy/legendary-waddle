<template>
  <div class="booking-page">
    <div class="header">
      <h1>🏥 预约挂号大厅</h1>
      <p>选择宠物与医生时段进行预约，号源实时扣减</p>
    </div>

    <!-- 选择宠物 -->
    <div class="pet-select-bar">
      <span class="label">就诊宠物：</span>
      <el-select v-model="selectedPetId" placeholder="请先选择宠物" style="width: 240px">
        <el-option
          v-for="p in pets"
          :key="p.id"
          :label="`${p.name}（${p.species}）`"
          :value="p.id"
        />
      </el-select>
      <el-button text type="primary" @click="fetchPets">刷新宠物</el-button>
    </div>

    <!-- 医生号源列表 -->
    <div class="doctor-list">
      <el-empty v-if="!loading && schedules.length === 0" description="暂无可预约号源，请联系医院排班" />

      <div class="doctor-card" v-for="s in schedules" :key="s.id">
        <div class="info">
          <h2>
            {{ vetName(s.vetId) }}
            <span class="title">{{ vetTitle(s.vetId) }}</span>
          </h2>
          <p>时段：{{ fmtTime(s.startTime) }} - {{ fmtTime(s.endTime) }}</p>
          <p class="stock" :class="{ danger: s.remainNum <= 0 }">
            剩余号源：<b>{{ s.remainNum }}</b> / {{ s.totalNum }} 个
          </p>
        </div>

        <div class="action">
          <el-button
            type="primary"
            size="large"
            :loading="loadingId === s.id"
            :disabled="s.remainNum <= 0 || !selectedPetId || (loadingId !== null && loadingId !== s.id)"
            @click="handleBook(s)"
          >
            {{ s.remainNum <= 0 ? '已约满' : loadingId === s.id ? '抢号中...' : '立即预约' }}
          </el-button>
        </div>
      </div>
    </div>

    <!-- 我的预约 -->
    <div class="mine-section" v-if="myAppointments.length > 0">
      <h3>📋 我的预约</h3>
      <div class="appointment-item" v-for="a in myAppointments" :key="a.id">
        <div class="a-main">
          <span class="a-pet">{{ petName(a.petId) }}</span>
          <span class="a-vet">{{ vetName(a.vetId) }}</span>
          <span class="a-time">{{ fmtTime2(a.scheduleStart) }}</span>
        </div>
        <el-tag :type="statusType(a.status)" size="small">{{ statusText(a.status) }}</el-tag>
        <span class="a-no">单号：{{ a.appointmentNo }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

// 宠物列表
const pets = ref<any[]>([])
const selectedPetId = ref<number | null>(null)

// 号源列表
const schedules = ref<any[]>([])
const loading = ref(false)

// 医生映射
const vetMap = ref<Record<number, any>>({})

// 我的预约
const myAppointments = ref<any[]>([])
const scheduleMap = ref<Record<number, any>>({})

const loadingId = ref<number | null>(null)

// 拉取宠物列表
const fetchPets = async () => {
  try {
    const res: any = await http.get('/pet/pets', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code === 0) {
      pets.value = res.data?.records || []
      if (!selectedPetId.value && pets.value.length > 0) {
        selectedPetId.value = pets.value[0].id
      }
    }
  } catch (e) {
    ElMessage.error('宠物列表加载失败')
  }
}

// 拉取医生列表
const fetchVets = async () => {
  try {
    const res: any = await http.get('/vet/vets', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code === 0) {
      const map: Record<number, any> = {}
      ;(res.data?.records || []).forEach((v: any) => {
        map[v.id] = v
      })
      vetMap.value = map
    }
  } catch (e) {
    // 医生列表失败不阻塞预约
  }
}

// 拉取号源列表
const fetchSchedules = async () => {
  loading.value = true
  try {
    const res: any = await http.get('/appointment/schedules', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code === 0) {
      schedules.value = res.data?.records || []
    } else {
      ElMessage.error(res.message || '号源加载失败')
      schedules.value = []
    }
  } catch (e: any) {
    ElMessage.error('号源加载失败，后端服务未启动')
    schedules.value = []
  } finally {
    loading.value = false
  }
}

// 拉取我的预约
const fetchMine = async () => {
  try {
    const res: any = await http.get('/appointment/appointments/mine', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code === 0) {
      myAppointments.value = res.data?.records || []
      // 用号源 id 关联，后续取时段
      const schedMap: Record<number, any> = {}
      schedules.value.forEach((s: any) => (schedMap[s.id] = s))
      scheduleMap.value = schedMap
    }
  } catch (e) {
    // 未登录或失败，静默
  }
}

// 预约
const handleBook = async (s: any) => {
  if (!selectedPetId.value) {
    return ElMessage.warning('请先选择就诊宠物')
  }
  if (s.remainNum <= 0) return

  loadingId.value = s.id
  try {
    const res: any = await http.post('/appointment/appointments', {
      scheduleId: s.id,
      petId: selectedPetId.value,
      vetId: s.vetId,
    })

    if (res.code === 0) {
      ElMessage.success(`预约成功！单号：${res.data.appointmentNo}，请尽快支付`)
      // 刷新号源 + 我的预约
      await fetchSchedules()
      await fetchMine()
    } else {
      // 业务错误码
      if (res.code === 4002) ElMessage.error('手慢了！号源已被抢光')
      else if (res.code === 4003) ElMessage.error('该宠物已预约此时段，请勿重复预约')
      else ElMessage.error(res.message || '预约失败')
      await fetchSchedules()
    }
  } catch (e: any) {
    ElMessage.error('预约失败，请稍后重试')
  } finally {
    loadingId.value = null
  }
}

// 工具方法
const vetName = (vetId: number) => vetMap.value[vetId]?.realName || `医生 #${vetId}`
const vetTitle = (vetId: number) => vetMap.value[vetId]?.title || ''
const petName = (petId: number) => pets.value.find((p) => p.id === petId)?.name || `宠物 #${petId}`

const fmtTime = (t: string) => {
  if (!t) return ''
  const d = new Date(t)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
const fmtTime2 = (t: string) => (t ? fmtTime(t) : '--')

const statusText = (s: string) => {
  const map: Record<string, string> = {
    PENDING_PAY: '待支付',
    PAID: '已支付',
    CHECKED_IN: '已签到',
    IN_PROGRESS: '就诊中',
    DONE: '已完成',
    CANCELLED: '已取消',
  }
  return map[s] || s
}
const statusType = (s: string): any => {
  const map: Record<string, any> = {
    PENDING_PAY: 'warning',
    PAID: 'success',
    CHECKED_IN: 'primary',
    IN_PROGRESS: 'primary',
    DONE: 'info',
    CANCELLED: 'info',
  }
  return map[s] || 'info'
}

onMounted(async () => {
  await Promise.all([fetchPets(), fetchVets(), fetchSchedules()])
  await fetchMine()
})
</script>

<style scoped>
.booking-page { padding: 30px 40px; max-width: 900px; margin: 0 auto; }
.header { margin-bottom: 24px; text-align: center; }
.header h1 { font-size: 28px; color: #303133; margin-bottom: 8px; }
.header p { color: #909399; margin: 0; }

.pet-select-bar { display: flex; align-items: center; gap: 8px; margin-bottom: 24px; padding: 14px 16px; background: #f5f7fa; border-radius: 10px; }
.pet-select-bar .label { color: #606266; font-weight: 500; }

.doctor-list { display: flex; flex-direction: column; gap: 16px; }
.doctor-card { background: #fff; border: 1px solid #ebeef5; border-radius: 12px; padding: 22px 24px; display: flex; justify-content: space-between; align-items: center; box-shadow: 0 4px 12px rgba(0,0,0,0.03); transition: all 0.3s; }
.doctor-card:hover { box-shadow: 0 8px 24px rgba(43,124,255,0.08); border-color: #c6e2ff; }
.info h2 { margin: 0 0 10px 0; font-size: 20px; color: #303133; }
.title { font-size: 13px; color: #2b7cff; background: #eef5ff; padding: 2px 8px; border-radius: 4px; margin-left: 8px; vertical-align: middle; font-weight: normal; }
.info p { margin: 0 0 8px 0; color: #606266; font-size: 14px; }
.stock { font-size: 15px; color: #e6a23c; }
.stock b { font-size: 18px; }
.stock.danger { color: #f56c6c; }
.action .el-button { width: 120px; border-radius: 8px; }

.mine-section { margin-top: 32px; }
.mine-section h3 { font-size: 18px; color: #303133; margin-bottom: 12px; }
.appointment-item { display: flex; align-items: center; gap: 16px; padding: 14px 16px; background: #fff; border: 1px solid #ebeef5; border-radius: 10px; margin-bottom: 10px; }
.a-main { display: flex; gap: 12px; align-items: center; flex: 1; }
.a-pet { font-weight: 600; color: #303133; }
.a-vet { color: #606266; }
.a-time { color: #909399; font-size: 13px; }
.a-no { color: #c0c4cc; font-size: 12px; }
</style>
