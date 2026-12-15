<template>
  <div class="patients">
    <div class="header">
      <h1>待接诊患者</h1>
      <div class="header-actions">
        <el-select v-model="selectedDate" placeholder="选择日期" style="width: 150px" @change="fetchPending">
          <el-option v-for="d in dateOptions" :key="d.value" :label="d.label" :value="d.value" />
        </el-select>
        <el-select v-model="filterVetId" placeholder="全部医生" clearable style="width: 160px" @change="fetchPending">
          <el-option v-for="v in vets" :key="v.id" :label="v.realName" :value="v.id" />
        </el-select>
        <el-tag type="danger" effect="dark" round>
          {{ selectedDateLabel }}排队：{{ totalPatients }} 位
        </el-tag>
      </div>
    </div>

    <el-table v-if="patientList.length > 0 || loading" :data="patientList" style="width: 100%" stripe border v-loading="loading">
      <el-table-column prop="petName" label="宠物名" width="110" />
      <el-table-column prop="petBreed" label="品种" width="110" />
      <el-table-column prop="petGender" label="性别" width="70" />
      <el-table-column prop="vetName" label="医生" width="100" />
      <el-table-column prop="scheduleTime" label="预约时段" width="180" />
      <el-table-column prop="appointmentNo" label="预约单号" width="200" />
      <el-table-column label="复诊计划" min-width="180">
        <template #default="scope">
          <template v-if="scope.row.followUp">
            <el-tag :type="scope.row.followUp.status === 'PENDING' ? 'warning' : 'info'" size="small">
              {{ scope.row.followUp.typeText }}·{{ scope.row.followUp.title }} {{ scope.row.followUp.dateText }}
            </el-tag>
          </template>
          <span v-else style="color: #909399">无</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default>
          <el-tag type="warning">待接诊</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120">
        <template #default="scope">
          <el-button type="primary" size="small" @click="startDiagnosis(scope.row)">
            接诊
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && patientList.length === 0" description="暂无待接诊患者" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

const router = useRouter()

const loading = ref(false)
const patientList = ref<any[]>([])
const vets = ref<any[]>([])
const filterVetId = ref<number | null>(null)

// 日期筛选：今天 ~ 未来 15 天
const selectedDate = ref('')
const dateOptions = ref<{ label: string; value: string }[]>([])
const selectedDateLabel = computed(() =>
  dateOptions.value.find((d) => d.value === selectedDate.value)?.label || '当前'
)

const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
const buildDateOptions = () => {
  const list: { label: string; value: string }[] = []
  for (let i = 0; i < 15; i++) {
    const d = new Date()
    d.setDate(d.getDate() + i)
    const mm = String(d.getMonth() + 1).padStart(2, '0')
    const dd = String(d.getDate()).padStart(2, '0')
    const value = `${d.getFullYear()}-${mm}-${dd}`
    const week = WEEK[d.getDay()]
    const prefix = i === 0 ? '今天 ' : i === 1 ? '明天 ' : ''
    list.push({ label: `${prefix}${mm}-${dd} ${week}`, value })
  }
  dateOptions.value = list
  selectedDate.value = list[0].value
}

const totalPatients = computed(() => patientList.value.length)

// 性别：M/F 转公/母
const genderText = (g: string | null | undefined) => {
  if (g === 'M') return '公'
  if (g === 'F') return '母'
  return g || '-'
}

// 随访类型中文
const followUpTypeText = (t: string) => {
  if (t === 'REVISIT') return '复诊'
  if (t === 'VACCINE') return '接种'
  if (t === 'REVIEW') return '复查'
  return t || '计划'
}

// 格式化预约时段
const formatTime = (start: string, end: string) => {
  if (!start) return '-'
  const s = start.replace('T', ' ').substring(5, 16)
  const e = end ? end.replace('T', ' ').substring(11, 16) : ''
  return `${s} - ${e}`
}

// 拉取医生列表（用于筛选下拉 + join 医生名）
const fetchVets = async () => {
  try {
    const res: any = await http.get('/vet/vets', { params: { pageNum: 1, pageSize: 100 } })
    vets.value = res?.data?.records || res?.records || []
  } catch (e) {
    console.warn('拉取医生列表失败', e)
  }
}

const fetchPending = async () => {
  loading.value = true
  try {
    const params: any = { pageNum: 1, pageSize: 50, date: selectedDate.value }
    if (filterVetId.value != null) params.vetId = filterVetId.value
    const res: any = await http.get('/appointment/appointments/vet/pending', { params })
    const records = res?.data?.records || res?.records || []

    // 逐个 join 宠物信息（名字/品种/性别）+ 复诊计划
    const list = await Promise.all(records.map(async (a: any) => {
      let petName = '未知'
      let petBreed = '-'
      let petGender = '-'
      try {
        const petRes: any = await http.get(`/pet/pets/${a.petId}`)
        const pet = petRes?.data
        if (pet) {
          petName = pet.name || '未知'
          petBreed = pet.breed || '-'
          petGender = genderText(pet.gender)
        }
      } catch (e) {
        console.warn('查询宠物失败', e)
      }

      // 复诊计划：优先显示待执行的最近一条，没有则显示最近一条已完成/已取消的
      let followUp: any = null
      try {
        const fuRes: any = await http.get('/record/follow-ups', {
          params: { petId: a.petId, pageNum: 1, pageSize: 20 }
        })
        const plans = fuRes?.data?.records || fuRes?.records || []
        if (plans.length > 0) {
          const pending = plans
            .filter((p: any) => p.status === 'PENDING')
            .sort((x: any, y: any) => (x.plannedDate || '').localeCompare(y.plannedDate || ''))
          const pick = pending[0] || plans[0]
          if (pick) {
            followUp = {
              typeText: followUpTypeText(pick.type),
              title: pick.title || '',
              dateText: (pick.plannedDate || '').substring(5, 10),
              status: pick.status
            }
          }
        }
      } catch (e) {
        console.warn('查询复诊计划失败', e)
      }

      const vetName = vets.value.find((v: any) => v.id === a.vetId)?.realName || '未知医生'
      return {
        ...a,
        petName,
        petBreed,
        petGender,
        vetName,
        followUp,
        scheduleTime: formatTime(a.scheduleStart, a.scheduleEnd)
      }
    }))

    patientList.value = list
  } catch (e) {
    ElMessage.error('拉取待接诊列表失败')
  } finally {
    loading.value = false
  }
}

const startDiagnosis = (row: any) => {
  // 携带预约信息跳转接诊台
  router.push({
    path: '/workbench',
    query: {
      appointmentId: row.id,
      petId: row.petId,
      petName: row.petName,
      vetId: row.vetId,
      appointmentNo: row.appointmentNo,
      scheduleStart: row.scheduleStart,
      scheduleEnd: row.scheduleEnd
    }
  })
}

onMounted(async () => {
  buildDateOptions()
  await fetchVets()
  fetchPending()
})
</script>

<style scoped>
.patients { padding: 20px; background: #fff; border-radius: 8px; height: 100%; box-sizing: border-box; display: flex; flex-direction: column; }
.patients :deep(.el-empty) { flex: 1; }
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.header h1 { margin: 0; font-size: 20px; color: #333; }
.header-actions { display: flex; align-items: center; gap: 12px; }
</style>
