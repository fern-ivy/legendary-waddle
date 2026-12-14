<template>
  <div class="records-page">
    <div class="header">
      <h2>📁 电子病历库</h2>
      <p>所有病历均加密存储，查看操作会记录审计日志</p>
    </div>

    <div class="toolbar">
      <el-select v-model="filterVetId" placeholder="按医生筛选（全部）" clearable filterable
        style="width: 220px" @change="fetchRecords">
        <el-option v-for="v in vets" :key="v.id" :label="v.realName" :value="v.id" />
      </el-select>
    </div>

    <el-table :data="recordList" style="width: 100%" stripe border v-loading="loading">
      <el-table-column prop="petName" label="宠物" width="120" />
      <el-table-column prop="diagnosis" label="诊断结果" />
      <el-table-column prop="createdAt" label="就诊时间" width="180" />
      <el-table-column label="状态" width="100">
        <template #default>
          <el-tag type="success" effect="plain">已归档</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150">
        <template #default="scope">
          <el-button type="primary" size="small" @click="viewRecord(scope.row)">
            查看详情
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-if="!loading && recordList.length === 0" description="暂无病历记录" />

    <!-- 病历详情弹窗 -->
    <el-dialog v-model="showDetail" title="电子病历详情（密文解密展示）" width="600px">
      <div class="record-detail" v-loading="detailLoading">
        <p><b>宠物：</b>{{ currentRecord.petName }}</p>
        <p><b>就诊时间：</b>{{ currentRecord.createdAt }}</p>
        <p><b>主诉：</b>{{ currentRecord.chiefComplaint }}</p>
        <p><b>诊断结果：</b>{{ currentRecord.diagnosis }}</p>
        <p><b>处方备注：</b>{{ currentRecord.prescription || '无' }}</p>

        <div v-if="currentRecord.prescriptionItems && currentRecord.prescriptionItems.length" class="rx-list">
          <b>处方明细：</b>
          <div v-for="(item, idx) in currentRecord.prescriptionItems" :key="idx" class="rx-row">
            {{ item.drugName }}（{{ item.dosage || '-' }}）{{ item.usage || '' }}
          </div>
        </div>

        <div class="alert-box">
          🔒 审计提示：本次病历查看行为已被记录。
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

const loading = ref(false)
const detailLoading = ref(false)
const showDetail = ref(false)
const currentRecord = ref<any>({})
const recordList = ref<any[]>([])
const filterVetId = ref<number | null>(null)
const vets = ref<any[]>([])

const formatTime = (t: string) => {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 16)
}

const fetchRecords = async () => {
  loading.value = true
  try {
    // 医院视角：查看全部病例，可按医生筛选
    const params: any = { pageNum: 1, pageSize: 100 }
    if (filterVetId.value != null) params.vetId = filterVetId.value

    const res: any = await http.get('/record/records', { params })
    const records = res?.data?.records || res?.records || []

    // join 宠物名
    const list = await Promise.all(records.map(async (r: any) => {
      let petName = '未知'
      try {
        const petRes: any = await http.get(`/pet/pets/${r.petId}`)
        if (petRes?.data?.name) petName = petRes.data.name
      } catch (e) { /* ignore */ }
      return { ...r, petName, createdAt: formatTime(r.createdAt) }
    }))

    recordList.value = list
  } catch (e) {
    ElMessage.error('拉取病历列表失败')
  } finally {
    loading.value = false
  }
}

const fetchVets = async () => {
  try {
    const res: any = await http.get('/vet/vets', { params: { pageNum: 1, pageSize: 100 } })
    vets.value = res?.data?.records || res?.records || []
  } catch (e) { /* ignore */ }
}

const viewRecord = async (row: any) => {
  currentRecord.value = { ...row }
  showDetail.value = true
  detailLoading.value = true
  try {
    // 调详情接口（后端会记录 VIEW_RECORD 审计）
    const res: any = await http.get(`/record/records/${row.id}`)
    if (res?.data) {
      const d = res.data
      currentRecord.value = {
        ...currentRecord.value,
        ...d,
        createdAt: formatTime(d.createdAt)
      }
    }
    ElMessage.success('病历解密成功，操作已记录')
  } catch (e) {
    ElMessage.error('病历详情加载失败')
  } finally {
    detailLoading.value = false
  }
}

onMounted(() => {
  fetchVets()
  fetchRecords()
})
</script>

<style scoped>
.records-page { padding: 20px; background: #fff; border-radius: 8px; margin: 20px; }
.header { margin-bottom: 20px; }
.header h2 { margin: 0 0 5px 0; color: #303133; }
.header p { color: #909399; font-size: 13px; }
.toolbar { display: flex; gap: 12px; align-items: center; margin-bottom: 16px; }
.record-detail p { line-height: 1.8; color: #606266; margin: 6px 0; }
.rx-list { margin-top: 10px; color: #606266; }
.rx-row { padding: 6px 10px; background: #f5f7fa; border-radius: 4px; margin: 6px 0; font-size: 13px; }
.alert-box { margin-top: 20px; padding: 10px; background: #fdf6ec; color: #e6a23c; border-radius: 6px; font-size: 13px; }
</style>
