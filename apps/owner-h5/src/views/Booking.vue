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

    <!-- 选择日期（未来15天） -->
    <div class="date-select-bar">
      <span class="label">就诊日期：</span>
      <div class="date-list">
        <div
          class="date-item"
          v-for="d in dateList"
          :key="d.value"
          :class="{ active: d.value === selectedDate }"
          @click="selectedDate = d.value"
        >
          <div class="d-week">{{ d.week }}</div>
          <div class="d-day">{{ d.day }}</div>
        </div>
      </div>
    </div>

    <!-- 按医生筛选 -->
    <div class="vet-select-bar">
      <span class="label">就诊医生：</span>
      <el-select v-model="vetFilter" placeholder="全部医生（可按医生筛选）" clearable filterable style="width: 240px">
        <el-option v-for="v in vets" :key="v.id" :label="`${v.realName}（${v.title || '医生'}）`" :value="v.id" />
      </el-select>
      <span class="vet-tip" v-if="vetFilter">当前只显示「{{ vetName(vetFilter) }}」的号源</span>
    </div>

    <div class="doctor-list">
      <el-empty v-if="!loading && groupedSchedules.length === 0" description="该日期暂无可预约号源" />

      <div class="doctor-card" v-for="g in groupedSchedules" :key="g.vetId">
        <div class="info">
          <h2>
            {{ vetName(g.vetId) }}
            <span class="title">{{ vetTitle(g.vetId) }}</span>
          </h2>
          <p class="hint">选择就诊时段：</p>
        </div>

        <div class="slots">
          <div
            class="slot"
            v-for="s in g.schedules"
            :key="s.id"
            :class="{ full: s.remainNum <= 0 }"
            @click="handleBook(s)"
          >
            <div class="slot-time">{{ fmtTime(s.startTime) }} - {{ fmtTime(s.endTime) }}</div>
            <div class="slot-stock" :class="{ danger: s.remainNum <= 0 }">
              {{ s.remainNum <= 0 ? '已约满' : `剩 ${s.remainNum} 号` }}
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 我的预约 -->
    <div class="mine-section" v-if="myAppointments.length > 0">
      <h3>📋 我的预约 <span class="mine-tip">待支付 {{ payTimeoutMinutes }} 分钟未支付将自动取消并释放号源</span></h3>
      <div class="appointment-item" v-for="a in myAppointments" :key="a.id">
        <div class="a-main">
          <span class="a-pet">{{ petName(a.petId) }}</span>
          <span class="a-vet">{{ vetName(a.vetId) }}</span>
          <span class="a-time">{{ fmtTime2(a.scheduleStart) }}</span>
        </div>
        <el-tag :type="statusType(a.status)" size="small">{{ statusText(a.status) }}</el-tag>
        <span class="a-no">单号：{{ a.appointmentNo }}</span>
        <el-button
          v-if="a.status === 'PENDING_PAY'"
          size="small"
          type="primary"
          :loading="payingId === a.id"
          @click="handlePay(a)"
        >去支付</el-button>
        <el-button
          v-if="a.status === 'PENDING_PAY'"
          size="small"
          type="danger"
          plain
          :loading="cancellingId === a.id"
          @click="handleCancel(a)"
        >取消预约</el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '@petclinic/shared'

const route = useRoute()
// 从复诊计划/医生详情跳转过来时带参数：vetId 只看该医生号源，petId 直接选中宠物
const vetFilter = ref<number | null>(Number(route.query.vetId) || null)

// 支付超时分钟数（与后端 pay-timeout-minutes 对齐，仅用于提示展示）
const payTimeoutMinutes = ref(15)
const cancellingId = ref<number | null>(null)
const payingId = ref<number | null>(null)

// 宠物列表
const pets = ref<any[]>([])
const selectedPetId = ref<number | null>(null)

// 号源列表
const schedules = ref<any[]>([])
const loading = ref(false)

// 日期选择（未来15天）
const dateList = ref<any[]>([])
const selectedDate = ref<string>('')

// 生成未来15天日期列表
const buildDateList = () => {
  const list: any[] = []
  const weekMap = ['日', '一', '二', '三', '四', '五', '六']
  const now = new Date()
  for (let i = 0; i < 15; i++) {
    const d = new Date(now.getFullYear(), now.getMonth(), now.getDate() + i)
    const value = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    list.push({
      value,
      week: i === 0 ? '今天' : `周${weekMap[d.getDay()]}`,
      day: `${d.getMonth() + 1}/${d.getDate()}`,
    })
  }
  dateList.value = list
  selectedDate.value = list[0].value
}

// 医生映射
const vetMap = ref<Record<number, any>>({})
// 医生列表（用于筛选下拉）
const vets = ref<any[]>([])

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
      const qPetId = Number(route.query.petId)
      if (!selectedPetId.value && qPetId && pets.value.some((p: any) => p.id === qPetId)) {
        selectedPetId.value = qPetId
      }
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
      vets.value = res.data?.records || []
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
    const res: any = await http.get('/appointment/schedules', { params: { pageNum: 1, pageSize: 300 } })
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

// 按医生分组号源（时段自选，且按选中日期过滤）
const groupedSchedules = computed(() => {
  const map = new Map<number, any[]>()
  schedules.value.forEach((s: any) => {
    // 按选中日期过滤
    const dateStr = (s.startTime || '').slice(0, 10)
    if (selectedDate.value && dateStr !== selectedDate.value) return
    // 按指定医生过滤（复诊/医生详情跳转进入时）
    if (vetFilter.value && s.vetId !== vetFilter.value) return
    if (!map.has(s.vetId)) map.set(s.vetId, [])
    map.get(s.vetId)!.push(s)
  })
  return Array.from(map.entries()).map(([vetId, list]) => ({ vetId, schedules: list }))
})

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

// 支付预约（模拟支付，把待支付推进为已支付）
const handlePay = async (a: any) => {
  try {
    await ElMessageBox.confirm(
      `确认支付「${petName(a.petId)} · ${vetName(a.vetId)} · ${fmtTime2(a.scheduleStart)}」的预约费用吗？`,
      '支付确认',
      { confirmButtonText: '确认支付', cancelButtonText: '再想想', type: 'info' }
    )
  } catch (e) {
    return // 用户取消
  }

  payingId.value = a.id
  try {
    const res: any = await http.post(`/appointment/appointments/${a.id}/pay`)
    if (res.code === 0) {
      ElMessage.success('支付成功，请按时到院就诊')
      await fetchMine()
    } else {
      ElMessage.error(res.message || '支付失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '支付失败，请稍后重试')
  } finally {
    payingId.value = null
  }
}

// 取消预约
const handleCancel = async (a: any) => {
  try {
    await ElMessageBox.confirm(
      `确定取消预约「${petName(a.petId)} · ${vetName(a.vetId)} · ${fmtTime2(a.scheduleStart)}」吗？取消后号源将释放。`,
      '取消预约',
      { confirmButtonText: '确认取消', cancelButtonText: '再想想', type: 'warning' }
    )
  } catch (e) {
    return // 用户取消
  }

  cancellingId.value = a.id
  try {
    const res: any = await http.post(`/appointment/appointments/${a.id}/cancel`)
    if (res.code === 0) {
      ElMessage.success('预约已取消，号源已释放')
      await fetchSchedules()
      await fetchMine()
    } else {
      ElMessage.error(res.message || '取消失败')
    }
  } catch (e: any) {
    ElMessage.error('取消失败，请稍后重试')
  } finally {
    cancellingId.value = null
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
  buildDateList()
  await Promise.all([fetchPets(), fetchVets(), fetchSchedules()])
  await fetchMine()
})
</script>

<style scoped>
.booking-page { padding: 30px 40px; max-width: 900px; margin: 0 auto; }
.header { margin-bottom: 24px; text-align: center; }
.header h1 { font-size: 28px; color: #303133; margin-bottom: 8px; }
.header p { color: #909399; margin: 0; }

.pet-select-bar { display: flex; align-items: center; gap: 8px; margin-bottom: 16px; padding: 14px 16px; background: #f5f7fa; border-radius: 10px; }
.pet-select-bar .label { color: #606266; font-weight: 500; }

.date-select-bar { display: flex; align-items: center; gap: 12px; margin-bottom: 20px; padding: 12px 16px; background: #f5f7fa; border-radius: 10px; }
.date-select-bar .label { color: #606266; font-weight: 500; flex-shrink: 0; }
.date-list { display: flex; gap: 8px; overflow-x: auto; padding: 2px; }
.date-item {
  min-width: 56px; padding: 8px 10px; border-radius: 8px; cursor: pointer;
  text-align: center; background: #fff; border: 1px solid #e0e6ef; transition: all 0.2s;
  flex-shrink: 0;
}
.date-item:hover { border-color: #2b7cff; }
.date-item.active { background: #2b7cff; border-color: #2b7cff; }
.date-item .d-week { font-size: 12px; color: #909399; margin-bottom: 2px; }
.date-item .d-day { font-size: 14px; font-weight: 600; color: #303133; }
.date-item.active .d-week { color: rgba(255,255,255,0.85); }
.date-item.active .d-day { color: #fff; }

.vet-select-bar { display: flex; align-items: center; gap: 8px; margin-bottom: 16px; padding: 14px 16px; background: #f5f7fa; border-radius: 10px; }
.vet-select-bar .label { color: #606266; font-weight: 500; }
.vet-select-bar .vet-tip { color: #909399; font-size: 13px; margin-left: 4px; }

.doctor-list { display: flex; flex-direction: column; gap: 16px; }
.doctor-card { background: #fff; border: 1px solid #ebeef5; border-radius: 12px; padding: 20px 24px; box-shadow: 0 4px 12px rgba(0,0,0,0.03); transition: all 0.3s; }
.doctor-card:hover { box-shadow: 0 8px 24px rgba(43,124,255,0.08); border-color: #c6e2ff; }
.info h2 { margin: 0 0 6px 0; font-size: 20px; color: #303133; }
.title { font-size: 13px; color: #2b7cff; background: #eef5ff; padding: 2px 8px; border-radius: 4px; margin-left: 8px; vertical-align: middle; font-weight: normal; }
.info p { margin: 0 0 10px 0; color: #606266; font-size: 14px; }
.info .hint { color: #909399; font-size: 13px; margin-bottom: 12px; }

.slots { display: grid; grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 10px; }
.slot {
  border: 1px solid #e0e6ef; border-radius: 8px; padding: 10px 12px;
  cursor: pointer; text-align: center; transition: all 0.2s;
  background: #fafcff;
}
.slot:hover { border-color: #2b7cff; background: #eef5ff; transform: translateY(-2px); }
.slot.full { cursor: not-allowed; background: #f5f5f5; opacity: 0.6; }
.slot.full:hover { border-color: #e0e6ef; transform: none; }
.slot-time { font-size: 14px; font-weight: 600; color: #303133; margin-bottom: 4px; }
.slot-stock { font-size: 12px; color: #67c23a; }
.slot-stock.danger { color: #f56c6c; }
.stock { font-size: 15px; color: #e6a23c; }
.stock b { font-size: 18px; }
.stock.danger { color: #f56c6c; }

.mine-section { margin-top: 32px; }
.mine-section h3 { font-size: 18px; color: #303133; margin-bottom: 12px; }
.mine-tip { font-size: 12px; color: #e6a23c; font-weight: normal; margin-left: 8px; }
.appointment-item { display: flex; align-items: center; gap: 16px; padding: 14px 16px; background: #fff; border: 1px solid #ebeef5; border-radius: 10px; margin-bottom: 10px; }
.a-main { display: flex; gap: 12px; align-items: center; flex: 1; }
.a-pet { font-weight: 600; color: #303133; }
.a-vet { color: #606266; }
.a-time { color: #909399; font-size: 13px; }
.a-no { color: #c0c4cc; font-size: 12px; }
</style>
