<template>
  <div class="doctors-page">
    <div class="header">
      <h1>🩺 医生团队</h1>
      <p class="sub-title">专业执业兽医团队，为您的爱宠提供优质诊疗服务</p>
    </div>

    <div v-loading="loading" class="doctor-grid">
      <el-card v-for="doc in doctors" :key="doc.id" class="doctor-card" shadow="hover">
        <div class="doctor-header" @click="goDetail(doc.id)">
          <div class="avatar">{{ (doc.realName || '医').charAt(0) }}</div>
          <div class="basic">
            <h2>{{ doc.realName }}</h2>
            <span class="title">{{ doc.title }}</span>
          </div>
        </div>

        <div class="specialties" @click="goDetail(doc.id)">
          <el-tag
            v-for="sp in doc.specialties"
            :key="sp"
            size="small"
            effect="plain"
            type="primary"
            class="spec-tag"
          >{{ sp }}</el-tag>
          <span v-if="!doc.specialties || doc.specialties.length === 0" class="empty-spec">暂无专长信息</span>
        </div>

        <div class="license" @click="goDetail(doc.id)">
          <span class="label">执业证号</span>
          <span class="value">{{ doc.licenseNo || '—' }}</span>
        </div>

        <div class="actions">
          <el-button type="primary" plain style="flex: 1" @click="goDetail(doc.id)">查看详情</el-button>
          <el-button type="primary" style="flex: 1" @click="goBooking(doc.id)">预约</el-button>
        </div>
      </el-card>

      <el-empty v-if="!loading && doctors.length === 0" description="暂无医生信息" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

const router = useRouter()
const doctors = ref<any[]>([])
const loading = ref(false)

const fetchDoctors = async () => {
  loading.value = true
  try {
    const res: any = await http.get('/vet/vets', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code === 0) {
      doctors.value = res.data?.records || []
    } else {
      ElMessage.error(res.message || '医生列表加载失败')
      doctors.value = []
    }
  } catch (e) {
    ElMessage.error('医生列表加载失败，后端服务未启动')
    doctors.value = []
  } finally {
    loading.value = false
  }
}

const goBooking = (vetId?: number) => {
  router.push(vetId ? { path: '/home/booking', query: { vetId: String(vetId) } } : '/home/booking')
}

const goDetail = (id: number) => {
  router.push(`/home/doctor/${id}`)
}

onMounted(fetchDoctors)
</script>

<style scoped>
.doctors-page { padding: 30px 40px; max-width: 1000px; margin: 0 auto; }
.header { margin-bottom: 30px; }
.header h1 { font-size: 26px; color: #303133; margin: 0 0 8px 0; }
.sub-title { color: #909399; font-size: 14px; margin: 0; }

.doctor-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 20px; min-height: 200px; }
.doctor-card { border-radius: 12px; border-top: 4px solid #2b7cff; transition: all 0.3s; }
.doctor-card:hover { transform: translateY(-5px); }

.doctor-header { display: flex; align-items: center; gap: 15px; margin-bottom: 18px; cursor: pointer; }
.avatar {
  width: 64px; height: 64px; border-radius: 50%;
  background: #eef5ff; color: #2b7cff;
  display: flex; justify-content: center; align-items: center;
  font-size: 28px; font-weight: bold; flex-shrink: 0;
}
.basic h2 { margin: 0 0 6px 0; font-size: 20px; color: #303133; }
.title { font-size: 13px; color: #2b7cff; background: #eef5ff; padding: 2px 8px; border-radius: 4px; }

.specialties { margin-bottom: 16px; min-height: 28px; cursor: pointer; }
.spec-tag { margin-right: 6px; margin-bottom: 4px; }
.empty-spec { color: #c0c4cc; font-size: 13px; }

.license { display: flex; gap: 8px; font-size: 13px; color: #909399; margin-bottom: 16px; cursor: pointer; }
.license .label { color: #c0c4cc; }

.actions { display: flex; gap: 10px; }
</style>
