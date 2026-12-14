<template>
  <div class="patients">
    <div class="header">
      <h1>今日待接诊患者</h1>
      <div class="header-actions">
        <el-select v-model="filterVetId" placeholder="全部医生" clearable style="width: 160px" @change="fetchPending">
          <el-option v-for="v in vets" :key="v.id" :label="v.realName" :value="v.id" />
        </el-select>
        <el-tag type="danger" effect="dark" round>
          当前排队：{{ totalPatients }} 位
        </el-tag>
      </div>
    </div>

    <el-table :data="patientList" style="width: 100%" stripe border v-loading="loading">
      <el-table-column prop="petName" label="宠物名" width="120" />
      <el-table-column prop="petBreed" label="品种" width="120" />
      <el-table-column prop="petGender" label="性别" width="80" />
      <el-table-column prop="vetName" label="医生" width="100" />
      <el-table-column prop="scheduleTime" label="预约时段" width="180" />
      <el-table-column prop="appointmentNo" label="预约单号" width="200" />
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

const totalPatients = computed(() => patientList.value.length)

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
    const params: any = { pageNum: 1, pageSize: 50 }
    if (filterVetId.value != null) params.vetId = filterVetId.value
    const res: any = await http.get('/appointment/appointments/vet/pending', { params })
    const records = res?.data?.records || res?.records || []

    // 逐个 join 宠物信息（拿名字/品种/性别）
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
          petGender = pet.gender || '-'
        }
      } catch (e) {
        console.warn('查询宠物失败', e)
      }
      const vetName = vets.value.find((v: any) => v.id === a.vetId)?.realName || '未知医生'
      return {
        ...a,
        petName,
        petBreed,
        petGender,
        vetName,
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
  await fetchVets()
  fetchPending()
})
</script>

<style scoped>
.patients { padding: 20px; background: #fff; border-radius: 8px; margin: 20px; }
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.header h1 { margin: 0; font-size: 20px; color: #333; }
.header-actions { display: flex; align-items: center; gap: 12px; }
</style>
