<template>
  <div class="records-page">
    <div class="header">
      <h2>📁 电子病历库</h2>
      <p>所有病历均加密存储，查看操作会记录审计日志</p>
    </div>

    <div class="toolbar">
      <el-select v-model="filterVetId" placeholder="按医生筛选（全部）" clearable filterable
        style="width: 220px" @change="onFilterChange">
        <el-option v-for="v in vets" :key="v.id" :label="v.realName" :value="v.id" />
      </el-select>
      <el-select v-model="filterFollowUp" placeholder="随访计划（全部）" clearable style="width: 180px"
        @change="onFilterChange">
        <el-option :value="true" label="有随访计划的病历" />
        <el-option :value="false" label="无随访计划的病历" />
      </el-select>
    </div>

    <div class="table-wrap" ref="wrapRef">
      <el-table :data="recordList" style="width: 100%" stripe border v-loading="loading"
        :row-style="{ height: rowHeight + 'px' }"
        :cell-style="{ padding: '0 12px' }">
        <el-table-column prop="petName" label="宠物" width="120" />
        <el-table-column prop="diagnosis" label="诊断结果" />
        <el-table-column prop="createdAt" label="就诊时间" width="180" />
        <el-table-column label="状态" width="100">
          <template #default>
            <el-tag type="success" effect="plain">已归档</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="scope">
            <el-button type="primary" size="small" @click="viewRecord(scope.row)">
              查看详情
            </el-button>
            <el-button type="success" size="small" plain @click="exportRecord(scope.row)">
              导出
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager" v-if="total > query.pageSize">
        <el-pagination background layout="prev, pager, next, total" :total="total"
          :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPageChange" />
      </div>
    </div>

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
    <template #footer>
      <el-button type="success" plain @click="exportCurrent">导出病历</el-button>
      <el-button @click="showDetail = false">关闭</el-button>
    </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'
import { useRowFill } from '../composables/useRowFill'

const wrapRef = ref<HTMLElement | null>(null)

const loading = ref(false)
const detailLoading = ref(false)
const showDetail = ref(false)
const currentRecord = ref<any>({})
const recordList = ref<any[]>([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10 })
const filterVetId = ref<number | null>(null)
const filterFollowUp = ref<boolean | null>(null)
const route = useRoute()
const vets = ref<any[]>([])

const { rowHeight } = useRowFill(recordList, wrapRef)

const formatTime = (t: string) => {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 16)
}

const fetchRecords = async () => {
  loading.value = true
  try {
    // 医院视角：查看全部病例，可按医生筛选，每页 10 条
    const params: any = { pageNum: query.pageNum, pageSize: query.pageSize }
    if (filterVetId.value != null) params.vetId = filterVetId.value
    if (filterFollowUp.value !== null && filterFollowUp.value !== undefined) {
      params.hasFollowUp = filterFollowUp.value
    }

    const res: any = await http.get('/record/records', { params })
    const records = res?.data?.records || res?.records || []
    total.value = Number(res?.data?.total ?? res?.total ?? 0)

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

const onPageChange = (p: number) => {
  query.pageNum = p
  fetchRecords()
}

const onFilterChange = () => {
  query.pageNum = 1
  fetchRecords()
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

/** 导出病历为 Word 可打开的 .doc 文件（导出前拉取完整解密详情，后端留审计） */
const buildRecordHtml = (r: any) => {
  const esc = (s: any) => String(s ?? '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  const items = r.prescriptionItems || []
  return `<html><head><meta charset="utf-8"><title>电子病历</title></head><body
    style="font-family:'Microsoft YaHei',sans-serif;max-width:700px;margin:30px auto;color:#303133;">
    <h2 style="text-align:center;border-bottom:2px solid #2E86C1;padding-bottom:10px;">宠物医院 电子病历单</h2>
    <p><b>宠物：</b>${esc(r.petName)}</p>
    <p><b>就诊时间：</b>${esc(formatTime(r.createdAt))}</p>
    <p><b>主诉：</b>${esc(r.chiefComplaint)}</p>
    <p><b>诊断结果：</b>${esc(r.diagnosis)}</p>
    <p><b>处方备注：</b>${esc(r.prescription || '无')}</p>
    ${items.length ? `<p><b>处方明细：</b></p>
    <table border="1" cellspacing="0" style="border-collapse:collapse;width:100%;font-size:13px;">
      <tr style="background:#E8F8F2;"><th style="padding:6px;">药品</th><th style="padding:6px;">剂量</th><th style="padding:6px;">用法</th></tr>
      ${items.map((it: any) => `<tr><td style="padding:6px;">${esc(it.drugName)}</td><td style="padding:6px;">${esc(it.dosage || '-')}</td><td style="padding:6px;">${esc(it.usage || '-')}</td></tr>`).join('')}
    </table>` : ''}
    <p style="margin-top:40px;color:#909399;font-size:12px;">本病历由系统导出，导出行为已被审计记录。</p>
  </body></html>`
}

const downloadRecord = (r: any) => {
  const blob = new Blob(['\ufeff' + buildRecordHtml(r)], { type: 'application/msword;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = `病历单-${r.petName || '宠物'}-${formatTime(r.createdAt).slice(0, 10)}.doc`
  a.click()
  URL.revokeObjectURL(a.href)
}

const exportRecord = async (row: any) => {
  try {
    const res: any = await http.get(`/record/records/${row.id}`)
    const d = res?.data || {}
    downloadRecord({ ...row, ...d, createdAt: d.createdAt || row.createdAt })
  } catch (e) {
    ElMessage.error('导出失败，病历详情加载失败')
  }
}

const exportCurrent = () => {
  if (!currentRecord.value?.id) return
  downloadRecord(currentRecord.value)
}

onMounted(() => {
  // 从总览「随访计划」卡片跳来时，自动带上随访筛选
  if (route.query.followUpOnly) {
    filterFollowUp.value = true
  }
  fetchVets()
  fetchRecords()
})
</script>

<style scoped>
.records-page { padding: 20px; background: #fff; border-radius: 8px; height: 100%; box-sizing: border-box; display: flex; flex-direction: column; }
.header { margin-bottom: 20px; }
.header h2 { margin: 0 0 5px 0; color: #303133; }
.header p { color: #909399; font-size: 13px; }
.toolbar { display: flex; gap: 12px; align-items: center; margin-bottom: 16px; }
.records-page .table-wrap { flex: 1; min-height: 0; display: flex; flex-direction: column; }
.records-page :deep(.el-table) { flex-shrink: 0; }
.pager { margin-top: auto; padding: 16px 0 0 0; display: flex; justify-content: flex-end; border-top: 1px solid #ebeef5; }
.records-page :deep(.el-empty) { flex: 1; }
.record-detail p { line-height: 1.8; color: #606266; margin: 6px 0; }
.rx-list { margin-top: 10px; color: #606266; }
.rx-row { padding: 6px 10px; background: #E8F8F2; border-radius: 4px; margin: 6px 0; font-size: 13px; }
.alert-box { margin-top: 20px; padding: 10px; background: #fdf6ec; color: #e6a23c; border-radius: 6px; font-size: 13px; }
</style>
