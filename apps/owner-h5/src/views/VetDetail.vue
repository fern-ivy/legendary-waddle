<template>
  <div class="vet-detail-page">
    <div class="back-bar">
      <el-button text @click="router.back()">← 返回医生团队</el-button>
    </div>

    <div v-loading="loading">
      <template v-if="vet">
        <!-- 医生头部 -->
        <div class="vet-hero">
          <div class="avatar">{{ (vet.realName || '医').charAt(0) }}</div>
          <div class="hero-info">
            <h1>{{ vet.realName }}</h1>
            <p class="title">{{ vet.title }}</p>
            <div class="tags">
              <el-tag v-for="sp in vet.specialties" :key="sp" size="small" type="primary" effect="plain" class="spec-tag">
                {{ sp }}
              </el-tag>
            </div>
          </div>
          <div class="hero-actions">
            <el-button type="primary" size="large" @click="goBooking">预约该医生</el-button>
          </div>
        </div>

        <!-- 详细介绍 -->
        <el-card shadow="never" class="detail-card">
          <template #header><span class="card-title">👨‍⚕️ 医生介绍</span></template>
          <div class="intro-text">
            <p>{{ vet.realName }}，{{ vet.title }}，长期从事小动物临床诊疗工作，拥有丰富的临床经验。</p>
            <p>擅长领域：{{ specialtyText }}。</p>
            <p>以专业、耐心、细致的诊疗服务，为每一只宠物的健康保驾护航。</p>
          </div>
        </el-card>

        <!-- 执业信息 -->
        <el-card shadow="never" class="detail-card">
          <template #header><span class="card-title">📜 执业信息</span></template>
          <div class="info-list">
            <div class="info-row"><span class="label">姓名</span><span class="value">{{ vet.realName }}</span></div>
            <div class="info-row"><span class="label">职称</span><span class="value">{{ vet.title }}</span></div>
            <div class="info-row"><span class="label">执业证号</span><span class="value">{{ vet.licenseNo || '—' }}</span></div>
            <div class="info-row"><span class="label">专长</span><span class="value">{{ specialtyText }}</span></div>
            <div class="info-row"><span class="label">入职时间</span><span class="value">{{ fmtTime(vet.createdAt) }}</span></div>
          </div>
        </el-card>
      </template>

      <el-empty v-if="!loading && !vet" description="医生信息不存在" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

const route = useRoute()
const router = useRouter()
const vet = ref<any>(null)
const loading = ref(false)

const vetId = route.params.id

const specialtyText = computed(() => {
  const sps = vet.value?.specialties
  return sps && sps.length > 0 ? sps.join('、') : '综合诊疗'
})

const fetchDetail = async () => {
  loading.value = true
  try {
    const res: any = await http.get(`/vet/vets/${vetId}`)
    if (res.code === 0) {
      vet.value = res.data
    } else {
      ElMessage.error(res.message || '医生不存在')
      vet.value = null
    }
  } catch (e) {
    ElMessage.error('详情加载失败，后端服务未启动')
    vet.value = null
  } finally {
    loading.value = false
  }
}

const fmtTime = (t: string) => {
  if (!t) return '—'
  const d = new Date(t)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

const goBooking = () => router.push({ path: '/home/booking', query: { vetId: String(vetId) } })

onMounted(fetchDetail)
</script>

<style scoped>
.vet-detail-page { padding: 30px 40px; max-width: 800px; margin: 0 auto; }
.back-bar { margin-bottom: 16px; }

.vet-hero {
  display: flex; align-items: center; gap: 24px;
  background: linear-gradient(135deg, #ffffff 0%, #f0f7ff 100%);
  border: 1px solid #e6f0ff; border-radius: 16px;
  padding: 30px; margin-bottom: 24px;
}
.avatar {
  width: 90px; height: 90px; border-radius: 50%;
  background: #eef5ff; color: #2b7cff;
  display: flex; justify-content: center; align-items: center;
  font-size: 42px; font-weight: bold; flex-shrink: 0;
}
.hero-info { flex: 1; }
.hero-info h1 { margin: 0 0 6px 0; font-size: 28px; color: #303133; }
.title { margin: 0 0 12px 0; color: #2b7cff; font-size: 15px; }
.tags { display: flex; gap: 8px; flex-wrap: wrap; }
.spec-tag { margin: 0; }
.hero-actions { flex-shrink: 0; }

.detail-card { border-radius: 12px; margin-bottom: 20px; }
.card-title { font-size: 15px; font-weight: 600; color: #303133; }

.intro-text p { margin: 0 0 10px 0; color: #606266; line-height: 1.8; font-size: 14px; }
.intro-text p:last-child { margin-bottom: 0; }

.info-list .info-row { display: flex; justify-content: space-between; padding: 11px 0; border-bottom: 1px dashed #f0f0f0; font-size: 14px; }
.info-list .info-row:last-child { border-bottom: none; }
.info-row .label { color: #909399; }
.info-row .value { color: #303133; font-weight: 500; }
</style>
