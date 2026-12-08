<template>
  <div class="patients">
    <div class="header">
      <h1>今日待接诊患者</h1>
      <el-tag type="danger" effect="dark" round>
        当前排队：{{ totalPatients }} 位
      </el-tag>
    </div>

    <el-table :data="patientList" style="width: 100%" stripe border v-loading="loading">
      <el-table-column prop="petName" label="宠物名" width="120" />
      <el-table-column prop="petBreed" label="品种" width="120" />
      <el-table-column prop="petGender" label="性别" width="80" />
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
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const loading = ref(false)
const patientList = ref<any[]>([])

const totalPatients = computed(() => patientList.value.length)

// 格式化预约时段
const formatTime = (start: string, end: string) => {
  if (!start) return '-'
  const s = start.replace('T', ' ').substring(5, 16)
  const e = end ? end.replace('T', ' ').substring(11, 16) : ''
  return `${s} - ${e}`
}

const fetchPending = async () => {
  if (!authStore.vetId) {
    ElMessage.warning('未定位到医生档案，请重新登录')
    return
  }
  loading.value = true
  try {
    const res: any = await http.get('/appointment/appointments/vet/pending', {
      params: { vetId: authStore.vetId, pageNum: 1, pageSize: 50 }
    })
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
      return {
        ...a,
        petName,
        petBreed,
        petGender,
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
      vetId: row.vetId
    }
  })
}

onMounted(fetchPending)
</script>

<style scoped>
.patients { padding: 20px; background: #fff; border-radius: 8px; margin: 20px; }
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.header h1 { margin: 0; font-size: 20px; color: #333; }
</style>
