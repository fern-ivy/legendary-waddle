<template>
  <div class="records-page">
    <div class="header">
      <h1>📁 宠物电子病历</h1>
      <p class="sub-title">就诊记录与处方，敏感信息全程加密存储</p>
    </div>

    <!-- 安全提示条 -->
    <div class="security-banner">
      <span class="lock">🔒</span>
      <span>病历主诉 / 诊断 / 处方均采用 <b>AES-256-GCM</b> 加密落库，数据库仅存密文，访问留痕可审计</span>
    </div>

    <!-- 选择宠物 -->
    <div class="pet-select-bar">
      <span class="label">就诊宠物：</span>
      <el-select v-model="selectedPetId" placeholder="请选择宠物" style="width: 240px" @change="onPetChange">
        <el-option v-for="p in pets" :key="p.id" :label="`${p.name}（${p.species}）`" :value="p.id" />
      </el-select>
    </div>

    <!-- 病历列表 -->
    <div v-loading="loading" class="record-list">
      <el-empty v-if="!loading && records.length === 0" description="该宠物暂无就诊病历" />

      <el-card v-for="rec in records" :key="rec.id" class="record-card" shadow="hover">
        <div class="record-header">
          <div class="record-title">
            <span class="doctor">{{ vetName(rec.vetId) }}</span>
            <span class="time">{{ fmtTime(rec.createdAt) }}</span>
          </div>
          <div class="record-ops">
            <el-tag size="small" type="success" effect="plain">已归档</el-tag>
            <el-button size="small" type="primary" plain @click="exportRecord(rec)">导出病历</el-button>
          </div>
        </div>

        <div class="record-body">
          <div class="field">
            <div class="field-label">🔎 主诉</div>
            <div class="field-value">{{ rec.chiefComplaint }}</div>
          </div>
          <div class="field">
            <div class="field-label">💊 诊断</div>
            <div class="field-value diagnosis">{{ rec.diagnosis }}</div>
          </div>
          <div class="field" v-if="rec.prescription">
            <div class="field-label">📋 处理意见</div>
            <div class="field-value">{{ rec.prescription }}</div>
          </div>

          <!-- 处方明细 -->
          <div class="field" v-if="rec.prescriptionItems && rec.prescriptionItems.length > 0">
            <div class="field-label">💉 处方明细</div>
            <el-table :data="rec.prescriptionItems" size="small" border class="prescription-table">
              <el-table-column prop="drugName" label="药品" />
              <el-table-column prop="dosage" label="剂量" width="120" />
              <el-table-column prop="usage" label="用法" />
            </el-table>
          </div>
        </div>
      </el-card>
    </div>

    <div class="pager" v-if="recordTotal > RECORD_PAGE_SIZE">
      <el-pagination background layout="prev, pager, next, total" :total="recordTotal"
        :page-size="RECORD_PAGE_SIZE" :current-page="recordPage" @current-change="onRecordPageChange" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

const route = useRoute()
const pets = ref<any[]>([])
const selectedPetId = ref<number | null>(null)
const records = ref<any[]>([])
const recordTotal = ref(0)
const recordPage = ref(1)
const RECORD_PAGE_SIZE = 10
const loading = ref(false)
const vetMap = ref<Record<number, any>>({})

const fetchPets = async () => {
  try {
    const res: any = await http.get('/pet/pets', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code === 0) {
      pets.value = res.data?.records || []
      // 宠物详情页跳转过来时带 petId 参数：直接选中对应宠物，无需再手动选择
      const qPetId = Number(route.query.petId)
      if (qPetId && pets.value.some((p: any) => p.id === qPetId)) {
        selectedPetId.value = qPetId
      }
      if (!selectedPetId.value && pets.value.length > 0) {
        selectedPetId.value = pets.value[0].id
      }
      if (selectedPetId.value) {
        fetchRecords()
      }
    }
  } catch (e) {
    ElMessage.error('宠物列表加载失败')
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
    // 医生列表失败不阻塞
  }
}

const fetchRecords = async () => {
  if (!selectedPetId.value) return
  loading.value = true
  try {
    const res: any = await http.get('/record/records', {
      params: { petId: selectedPetId.value, pageNum: recordPage.value, pageSize: RECORD_PAGE_SIZE },
    })
    if (res.code === 0) {
      records.value = res.data?.records || []
      recordTotal.value = Number(res.data?.total ?? 0)
    } else {
      ElMessage.error(res.message || '病历加载失败')
      records.value = []
      recordTotal.value = 0
    }
  } catch (e) {
    ElMessage.error('病历加载失败，后端服务未启动')
    records.value = []
    recordTotal.value = 0
  } finally {
    loading.value = false
  }
}

const onRecordPageChange = (p: number) => {
  recordPage.value = p
  fetchRecords()
}

const onPetChange = () => {
  recordPage.value = 1
  fetchRecords()
}

const vetName = (vetId: number) => vetMap.value[vetId]?.realName || `医生 #${vetId}`
const petNameOf = (petId: number) => pets.value.find((p) => p.id === petId)?.name || `宠物 #${petId}`

/** 导出单条病历为 Word 可打开的 .doc 文件 */
const exportRecord = (rec: any) => {
  const items = rec.prescriptionItems || []
  const esc = (s: any) => String(s ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  const html = `<html><head><meta charset="utf-8"><title>电子病历</title></head><body
    style="font-family:'Microsoft YaHei',sans-serif;max-width:700px;margin:30px auto;color:#303133;">
    <h2 style="text-align:center;border-bottom:2px solid #2b7cff;padding-bottom:10px;">宠物医院 电子病历单</h2>
    <p><b>宠物：</b>${esc(petNameOf(rec.petId))}</p>
    <p><b>接诊医生：</b>${esc(vetName(rec.vetId))}</p>
    <p><b>就诊时间：</b>${esc(fmtTime(rec.createdAt))}</p>
    <p><b>主诉：</b>${esc(rec.chiefComplaint)}</p>
    <p><b>诊断：</b>${esc(rec.diagnosis)}</p>
    <p><b>处理意见：</b>${esc(rec.prescription || '无')}</p>
    ${items.length ? `<p><b>处方明细：</b></p>
    <table border="1" cellspacing="0" style="border-collapse:collapse;width:100%;font-size:13px;">
      <tr style="background:#eef5ff;"><th style="padding:6px;">药品</th><th style="padding:6px;">剂量</th><th style="padding:6px;">用法</th></tr>
      ${items.map((it: any) => `<tr><td style="padding:6px;">${esc(it.drugName)}</td><td style="padding:6px;">${esc(it.dosage || '-')}</td><td style="padding:6px;">${esc(it.usage || '-')}</td></tr>`).join('')}
    </table>` : ''}
    <p style="margin-top:40px;color:#909399;font-size:12px;">本病历由系统导出，敏感信息全程加密存储。</p>
  </body></html>`
  const blob = new Blob(['\ufeff' + html], { type: 'application/msword;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = `病历单-${petNameOf(rec.petId)}-${String(rec.createdAt).slice(0, 10)}.doc`
  a.click()
  URL.revokeObjectURL(a.href)
}
const fmtTime = (t: string) => {
  if (!t) return ''
  const d = new Date(t)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

onMounted(() => {
  fetchPets()
  fetchVets()
})
</script>

<style scoped>
.records-page { padding: 30px 40px; max-width: 900px; margin: 0 auto; }
.header { margin-bottom: 20px; }
.header h1 { font-size: 26px; color: #303133; margin: 0 0 6px 0; }
.sub-title { color: #909399; font-size: 14px; margin: 0; }

.security-banner {
  display: flex; align-items: center; gap: 8px;
  background: #f0f9eb; color: #67c23a;
  padding: 12px 16px; border-radius: 8px;
  border-left: 3px solid #67c23a;
  font-size: 13px; margin-bottom: 20px;
}
.security-banner .lock { font-size: 18px; }
.security-banner b { color: #529b2e; }

.pet-select-bar { display: flex; align-items: center; gap: 8px; margin-bottom: 20px; padding: 12px 16px; background: #f5f7fa; border-radius: 10px; }
.pet-select-bar .label { color: #606266; font-weight: 500; }

.record-list { display: flex; flex-direction: column; gap: 16px; min-height: 200px; }
.record-card { border-radius: 12px; border-left: 4px solid #2b7cff; }

.record-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; padding-bottom: 12px; border-bottom: 1px dashed #ebeef5; }
.record-ops { display: flex; align-items: center; gap: 10px; }
.pager { margin-top: 20px; display: flex; justify-content: flex-end; }
.record-title { display: flex; align-items: center; gap: 12px; }
.doctor { font-size: 17px; font-weight: 600; color: #303133; }
.time { font-size: 13px; color: #909399; }

.record-body .field { margin-bottom: 14px; }
.record-body .field:last-child { margin-bottom: 0; }
.field-label { font-size: 13px; color: #909399; margin-bottom: 5px; }
.field-value { font-size: 14px; color: #303133; line-height: 1.7; }
.field-value.diagnosis { color: #2b7cff; font-weight: 500; }

.prescription-table { margin-top: 6px; }
</style>
