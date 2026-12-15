<template>
  <div class="workbench">
    <div class="page-header">
      <h1>🩺 接诊台</h1>
      <el-button v-if="!currentAppointment" @click="$router.push('/patients')">返回待接诊列表</el-button>
    </div>

    <!-- 未选择患者 -->
    <el-empty v-if="!currentAppointment" description="请从「待接诊患者」列表选择患者开始接诊">
      <el-button type="primary" @click="$router.push('/patients')">去选择患者</el-button>
    </el-empty>

    <template v-else>
      <!-- 宠物信息卡片 -->
      <el-card class="pet-card" shadow="never">
        <div class="pet-header">
          <div>
            <h3>🐾 {{ pet.name || '未知宠物' }}</h3>
            <p class="pet-meta">
              {{ pet.breed || '-' }} · {{ petGenderText }} · 体重 {{ pet.weightKg || '-' }}kg
            </p>
          </div>
          <el-tag type="warning">接诊中</el-tag>
        </div>
        <div class="pet-detail">
          <span>预约单号：{{ currentAppointment.appointmentNo }}</span>
          <span>预约时段：{{ scheduleTime }}</span>
        </div>
      </el-card>

      <!-- 历史病历 -->
      <el-card class="history-card" shadow="never">
        <template #header>
          <span class="card-title">📜 历史病历</span>
          <span class="history-count" v-if="historyRecords.length > 0">共 {{ historyRecords.length }} 次就诊</span>
        </template>

        <div v-loading="historyLoading">
          <el-empty v-if="!historyLoading && historyRecords.length === 0" description="该宠物暂无历史病历" :image-size="60" />

          <el-collapse v-else v-model="expandedHistory">
            <el-collapse-item v-for="rec in historyRecords" :key="rec.id" :name="rec.id">
              <template #title>
                <span class="history-title">
                  {{ fmtTime(rec.createdAt) }}
                  <el-tag size="small" type="info" effect="plain" style="margin-left: 8px">{{ rec.diagnosis }}</el-tag>
                </span>
              </template>

              <div class="history-body">
                <div class="h-field"><span class="h-label">主诉：</span>{{ rec.chiefComplaint }}</div>
                <div class="h-field"><span class="h-label">诊断：</span><b>{{ rec.diagnosis }}</b></div>
                <div class="h-field" v-if="rec.prescription"><span class="h-label">处理意见：</span>{{ rec.prescription }}</div>

                <div v-if="rec.prescriptionItems && rec.prescriptionItems.length" class="h-rx">
                  <div class="h-label">处方明细：</div>
                  <div v-for="(item, i) in rec.prescriptionItems" :key="i" class="h-rx-row">
                    {{ item.drugName }}（{{ item.dosage || '-' }}）{{ item.usage || '' }}
                  </div>
                </div>
              </div>
            </el-collapse-item>
          </el-collapse>
        </div>
      </el-card>

      <!-- 病历填写表单 -->
      <el-card class="form-card" shadow="never">
        <template #header>
          <span class="card-title">📝 填写病历</span>
        </template>

        <el-form :model="recordForm" label-position="top" :rules="formRules" ref="formRef">
          <el-form-item label="主诉" prop="chiefComplaint">
            <el-input v-model="recordForm.chiefComplaint" type="textarea" :rows="3"
              placeholder="如：最近一周皮肤瘙痒，掉毛严重，食欲正常…" />
          </el-form-item>

          <el-form-item label="诊断结果" prop="diagnosis">
            <el-input v-model="recordForm.diagnosis" type="textarea" :rows="2"
              placeholder="如：真菌性皮肤病" />
          </el-form-item>

          <el-form-item label="处方备注（可选）">
            <el-input v-model="recordForm.prescription" type="textarea" :rows="2"
              placeholder="如：注意饮食清淡，一周后复诊" />
          </el-form-item>

          <el-divider content-position="left">💊 处方明细</el-divider>

          <div v-for="(item, idx) in recordForm.prescriptionItems" :key="idx" class="rx-item">
            <el-select v-model="item.drugId" filterable remote clearable placeholder="搜索药品名选择"
              :remote-method="searchDrugs" :loading="drugSearching" style="width: 30%"
              @change="(val: any) => onDrugSelect(idx, val)">
              <el-option v-for="d in drugOptions" :key="d.id" :label="drugLabel(d)" :value="d.id" />
            </el-select>
            <el-input v-model="item.dosage" placeholder="剂量（如 250mg）" style="width: 20%" />
            <el-input-number v-model="item.quantity" :min="1" :max="999" placeholder="数量" style="width: 16%" />
            <el-input v-model="item.usage" placeholder="用法（如 每日两次）" style="width: 26%" />
            <el-button type="danger" text @click="removeRx(idx)">删除</el-button>
          </div>
          <el-button type="primary" plain size="small" @click="addRx">+ 添加药品</el-button>

          <el-divider content-position="left">📅 随访计划（可选）</el-divider>

          <div class="followup-block">
            <el-switch v-model="followUpEnabled" active-text="为该宠物开具随访计划" />
            <template v-if="followUpEnabled">
              <div class="followup-row">
                <el-select v-model="followUpForm.type" placeholder="计划类型" style="width: 160px">
                  <el-option label="复诊" value="REVISIT" />
                  <el-option label="疫苗接种" value="VACCINE" />
                  <el-option label="复查" value="REVIEW" />
                </el-select>
                <el-date-picker v-model="followUpForm.plannedDate" type="date" placeholder="计划日期"
                  value-format="YYYY-MM-DD" style="width: 180px" />
              </div>
              <el-input v-model="followUpForm.title" placeholder="计划标题（如：一周后复诊皮肤情况）" style="margin-top: 10px" />
              <el-input v-model="followUpForm.content" type="textarea" :rows="2"
                placeholder="计划说明（如：按时用药，注意伤口清洁，如有异常及时就医）" style="margin-top: 10px" />
            </template>
          </div>

          <div class="form-actions">
            <el-button type="primary" :loading="saving" @click="submitRecord">保存病历并完成接诊</el-button>
          </div>
        </el-form>
      </el-card>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { http } from '@petclinic/shared'

const route = useRoute()
const router = useRouter()

const formRef = ref<FormInstance>()
const saving = ref(false)
const pet = ref<any>({})
const currentAppointment = ref<any>(null)

// 历史病历
const historyRecords = ref<any[]>([])
const historyLoading = ref(false)
const expandedHistory = ref<number[]>([])

const recordForm = ref({
  chiefComplaint: '',
  diagnosis: '',
  prescription: '',
  prescriptionItems: [] as { drugId: number | null; drugName: string; dosage: string; usage: string; quantity: number | null }[]
})

// 药品搜索（选药下拉用）
const drugOptions = ref<any[]>([])
const drugSearching = ref(false)

const searchDrugs = async (keyword: string) => {
  drugSearching.value = true
  try {
    const res: any = await http.get('/pharmacy/drugs', {
      params: { keyword, pageNum: 1, pageSize: 50 }
    })
    drugOptions.value = res?.data?.records || res?.records || []
  } catch (e) {
    console.warn('搜索药品失败', e)
  } finally {
    drugSearching.value = false
  }
}

const drugLabel = (d: any) => {
  const stock = d.stock != null ? d.stock : '-'
  const unit = d.unit || ''
  return `${d.drugName}（${d.spec || '-'}，库存 ${stock}${unit}）`
}

const onDrugSelect = (idx: number, drugId: number | null) => {
  const item = recordForm.value.prescriptionItems[idx]
  if (drugId == null) {
    item.drugName = ''
    return
  }
  const d = drugOptions.value.find((x: any) => x.id === drugId)
  if (d) {
    item.drugName = d.drugName
    if (item.quantity == null) item.quantity = 1
  }
}

// 随访计划
const followUpEnabled = ref(false)
const followUpForm = ref({
  type: 'REVISIT',
  plannedDate: '',
  title: '',
  content: ''
})

const formRules = {
  chiefComplaint: [{ required: true, message: '请填写主诉', trigger: 'blur' }],
  diagnosis: [{ required: true, message: '请填写诊断结果', trigger: 'blur' }]
}

const petGenderText = computed(() => {
  const g = pet.value.gender
  if (g === 'M' || g === 'MALE' || g === '公' || g === '雄') return '公'
  if (g === 'F' || g === 'FEMALE' || g === '母' || g === '雌') return '母'
  return g || '-'
})

const scheduleTime = computed(() => {
  const a = currentAppointment.value
  if (!a || !a.scheduleStart) return '-'
  const s = a.scheduleStart.replace('T', ' ').substring(5, 16)
  const e = a.scheduleEnd ? a.scheduleEnd.replace('T', ' ').substring(11, 16) : ''
  return `${s} - ${e}`
})

const addRx = () => {
  recordForm.value.prescriptionItems.push({ drugId: null, drugName: '', dosage: '', usage: '', quantity: null })
}

const removeRx = (idx: number) => {
  recordForm.value.prescriptionItems.splice(idx, 1)
}

// 加载接诊上下文（从路由 query 传入）
const loadContext = async () => {
  const appointmentId = route.query.appointmentId
  const petId = route.query.petId
  if (!appointmentId || !petId) return

  currentAppointment.value = {
    id: Number(appointmentId),
    petId: Number(petId),
    vetId: Number(route.query.vetId),
    appointmentNo: (route.query.appointmentNo as string) || '',
    scheduleStart: (route.query.scheduleStart as string) || null,
    scheduleEnd: (route.query.scheduleEnd as string) || null
  }

  // 拉取宠物详情
  try {
    const petRes: any = await http.get(`/pet/pets/${petId}`)
    if (petRes?.data) pet.value = petRes.data
  } catch (e) {
    console.warn('查询宠物失败', e)
  }

  // 拉取历史病历
  await fetchHistory(Number(petId))
}

// 拉取该宠物的历史病历
const fetchHistory = async (petId: number) => {
  historyLoading.value = true
  try {
    const res: any = await http.get('/record/records', {
      params: { petId, pageNum: 1, pageSize: 50 }
    })
    const records = res?.data?.records || res?.records || []
    historyRecords.value = records.map((r: any) => ({
      ...r,
      createdAt: r.createdAt ? r.createdAt.replace('T', ' ').substring(0, 16) : '-'
    }))
    // 默认展开第一条（最近一次）
    if (historyRecords.value.length > 0) {
      expandedHistory.value = [historyRecords.value[0].id]
    }
  } catch (e) {
    console.warn('查询历史病历失败', e)
  } finally {
    historyLoading.value = false
  }
}

// 时间格式化（供历史病历折叠标题用）
const fmtTime = (t: string) => {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 16)
}

const submitRecord = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    if (!currentAppointment.value) {
      ElMessage.error('接诊信息缺失，请重新选择患者')
      return
    }
    const vetId = currentAppointment.value.vetId
    if (!vetId) {
      ElMessage.error('未定位到接诊医生，请返回待接诊列表重新选择')
      return
    }

    // 随访开关打开但表单不完整时，显式拦截，避免静默丢失复诊计划
    if (followUpEnabled.value && (!followUpForm.value.plannedDate || !followUpForm.value.title.trim())) {
      ElMessage.error('已开启随访计划，但计划日期或标题未填写，请补全后再保存')
      return
    }

    // 组装处方明细：至少要有药品名（选药或手填）
    const items = recordForm.value.prescriptionItems
      .filter((it) => it.drugName.trim() !== '')
      .map((it) => ({
        drugId: it.drugId,
        drugName: it.drugName,
        dosage: it.dosage,
        usage: it.usage,
        quantity: it.quantity
      }))

    saving.value = true
    try {
      // 1. 创建病历
      const res: any = await http.post('/record/records', {
        appointmentId: currentAppointment.value.id,
        petId: currentAppointment.value.petId,
        vetId,
        chiefComplaint: recordForm.value.chiefComplaint,
        diagnosis: recordForm.value.diagnosis,
        prescription: recordForm.value.prescription || '',
        prescriptionItems: items
      })
      const record = res?.data
      if (!record || !record.id) {
        ElMessage.error('病历创建失败')
        return
      }

      // 1.5 开具随访计划（若启用且填写完整）
      if (followUpEnabled.value && followUpForm.value.plannedDate && followUpForm.value.title.trim()) {
        try {
          await http.post('/record/follow-ups', {
            recordId: record.id,
            petId: currentAppointment.value.petId,
            vetId,
            type: followUpForm.value.type,
            title: followUpForm.value.title,
            content: followUpForm.value.content || '',
            plannedDate: followUpForm.value.plannedDate
          })
        } catch (e) {
          console.warn('开具随访计划失败', e)
          ElMessage.warning('随访计划开具失败，已保存病历')
        }
      }

      // 2. 完成接诊（预约状态流转 PAID -> DONE）
      try {
        await http.post(`/appointment/appointments/${currentAppointment.value.id}/complete`, null, {
          params: { vetId }
        })
      } catch (e) {
        console.warn('完成接诊状态流转失败', e)
      }

      ElMessage.success('病历保存成功，接诊完成')
      router.push('/records')
    } catch (e: any) {
      ElMessage.error(e?.response?.data?.message || '病历保存失败')
    } finally {
      saving.value = false
    }
  })
}

onMounted(loadContext)
</script>

<style scoped>
.workbench { padding: 20px; background: #fff; border-radius: 8px; height: 100%; box-sizing: border-box; overflow-y: auto; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.page-header h1 { margin: 0; font-size: 20px; color: #333; }
.pet-card { margin-bottom: 20px; border: 1px solid #ebeef5; }
.pet-header { display: flex; justify-content: space-between; align-items: flex-start; }
.pet-header h3 { margin: 0 0 6px 0; color: #303133; }
.pet-meta { margin: 0; color: #909399; font-size: 13px; }
.pet-detail { margin-top: 12px; display: flex; gap: 24px; color: #606266; font-size: 13px; }
.history-card { margin-bottom: 20px; border: 1px solid #ebeef5; }
.history-count { font-size: 12px; color: #909399; font-weight: normal; margin-left: 8px; }
.history-title { font-size: 14px; color: #606266; }
.history-body { padding: 4px 0 8px 0; }
.h-field { color: #606266; font-size: 13px; line-height: 1.9; }
.h-label { color: #909399; }
.h-rx { margin-top: 8px; }
.h-rx-row { padding: 5px 10px; background: #E8F8F2; border-radius: 4px; margin: 5px 0; font-size: 13px; color: #606266; }
.form-card { border: 1px solid #ebeef5; }
.card-title { font-weight: 600; color: #303133; }
.rx-item { display: flex; gap: 10px; margin-bottom: 10px; align-items: center; }
.followup-block { background: #E8F8F2; border: 1px dashed #dcdfe6; border-radius: 6px; padding: 14px; }
.followup-row { display: flex; gap: 12px; margin-top: 12px; }
.form-actions { margin-top: 24px; }
</style>
