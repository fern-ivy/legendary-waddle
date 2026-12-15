<template>
  <div class="stock-page">
    <div class="header">
      <h2>📦 库存管理</h2>
      <div>
        <el-button type="success" @click="openChange('IN')">入库</el-button>
        <el-button type="danger" @click="openChange('OUT')">出库</el-button>
      </div>
    </div>

    <!-- 筛选工具栏 -->
    <div class="filter-bar">
      <el-input
        v-model="query.keyword"
        placeholder="按药品名 / 厂家搜索"
        clearable
        style="width: 240px"
        @keyup.enter="onSearch"
        @clear="onSearch"
      >
        <template #prefix>🔍</template>
      </el-input>
      <el-button type="primary" @click="onSearch">查询</el-button>

      <el-select v-model="query.category" placeholder="按类别筛选（全部）" clearable style="width: 180px" @change="onSearch">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
      </el-select>

      <el-switch
        v-model="query.lowStockOnly"
        active-text="只看阈值预警药品"
        @change="onSearch"
      />
    </div>

    <el-table :data="list" style="width: 100%" stripe border v-loading="loading">
      <el-table-column prop="drugName" label="药品名" width="180" />
      <el-table-column prop="spec" label="规格" width="130" />
      <el-table-column prop="unit" label="单位" width="70" />
      <el-table-column label="当前库存" width="120">
        <template #default="scope">
          <el-tag :type="scope.row.lowStock ? 'danger' : 'success'" effect="dark">
            {{ scope.row.stock }} {{ scope.row.unit }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="warningStock" label="预警阈值" width="90" />
      <el-table-column label="状态" width="100">
        <template #default="scope">
          <el-tag v-if="scope.row.lowStock" type="danger" size="small">低库存</el-tag>
          <el-tag v-else type="success" size="small">正常</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="scope">
          <el-button type="success" size="small" @click="openChange('IN', scope.row)">入库</el-button>
          <el-button type="danger" size="small" @click="openChange('OUT', scope.row)">出库</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination background layout="prev, pager, next, total" :total="total"
        :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPageChange" />
    </div>

    <!-- 库存流水 -->
    <div class="logs">
      <h3>📜 库存流水</h3>
      <el-table :data="logs" style="width: 100%" stripe border v-loading="logLoading">
        <el-table-column prop="drugName" label="药品名" width="160" />
        <el-table-column label="类型" width="90">
          <template #default="scope">
            <el-tag :type="scope.row.type === 'IN' ? 'success' : 'danger'" size="small">
              {{ scope.row.type === 'IN' ? '入库' : '出库' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="quantity" label="数量" width="80" />
        <el-table-column prop="beforeStock" label="变动前" width="80" />
        <el-table-column prop="afterStock" label="变动后" width="80" />
        <el-table-column prop="reason" label="原因" />
        <el-table-column prop="createdAt" label="时间" width="160">
          <template #default="scope">{{ formatTime(scope.row.createdAt) }}</template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="logTotal"
          :page-size="logQuery.pageSize" :current-page="logQuery.pageNum" @current-change="onLogPageChange" />
      </div>
    </div>

    <!-- 出入库弹窗 -->
    <el-dialog v-model="dialogVisible" :title="changeType === 'IN' ? '入库' : '出库'" width="460px">
      <el-form :model="form" label-width="90px" :rules="rules" ref="formRef">
        <el-form-item label="药品">
          <el-select v-model="form.drugId" placeholder="选择药品" filterable style="width: 100%" :disabled="lockedDrug">
            <el-option v-for="d in list" :key="d.id" :label="`${d.drugName}（库存 ${d.stock}）`" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="数量" prop="quantity">
          <el-input-number v-model="form.quantity" :min="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="原因">
          <el-input v-model="form.reason" :placeholder="changeType === 'IN' ? '如 采购入库' : '如 销售出库'" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button :type="changeType === 'IN' ? 'success' : 'danger'" :loading="saving" @click="save">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { http } from '@petclinic/shared'

const loading = ref(false)
const logLoading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const changeType = ref<'IN' | 'OUT'>('IN')
const lockedDrug = ref(false)
const list = ref<any[]>([])
const logs = ref<any[]>([])
const logTotal = ref(0)
const total = ref(0)
const formRef = ref<FormInstance>()

const logQuery = reactive({ pageNum: 1, pageSize: 10 })

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  category: '',
  lowStockOnly: false
})
const form = reactive({ drugId: null as number | null, quantity: 1, reason: '' })

// 药品类别（与后端 category 字段取值一致）
const categories = [
  '抗生素', '驱虫药', '疫苗', '营养保健', '抗过敏',
  '抗炎', '消化系统', '皮肤外用药', '输液'
]

const rules: FormRules = {
  drugId: [{ required: true, message: '请选择药品', trigger: 'change' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }]
}

const formatTime = (t: string) => {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 16)
}

const fetchList = async () => {
  loading.value = true
  try {
    const params: any = { pageNum: query.pageNum, pageSize: query.pageSize }
    if (query.keyword) params.keyword = query.keyword
    if (query.category) params.category = query.category
    if (query.lowStockOnly) params.lowStockOnly = true

    const res: any = await http.get('/pharmacy/drugs', { params })
    list.value = res?.data?.records || res?.records || []
    total.value = Number(res?.data?.total ?? res?.total ?? 0)
  } catch (e) {
    ElMessage.error('拉取库存列表失败')
  } finally {
    loading.value = false
  }
}

const onSearch = () => {
  query.pageNum = 1
  fetchList()
}

const fetchLogs = async () => {
  logLoading.value = true
  try {
    const res: any = await http.get('/pharmacy/stock/logs', {
      params: { pageNum: logQuery.pageNum, pageSize: logQuery.pageSize }
    })
    logs.value = res?.data?.records || res?.records || []
    logTotal.value = Number(res?.data?.total ?? res?.total ?? 0)
  } catch (e) {
    // 流水加载失败不阻断主流程
  } finally {
    logLoading.value = false
  }
}

const onLogPageChange = (p: number) => {
  logQuery.pageNum = p
  fetchLogs()
}

const onPageChange = (p: number) => {
  query.pageNum = p
  fetchList()
}

const openChange = (type: 'IN' | 'OUT', row?: any) => {
  changeType.value = type
  lockedDrug.value = !!row
  Object.assign(form, { drugId: row ? row.id : null, quantity: 1, reason: '' })
  dialogVisible.value = true
}

const save = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      await http.post('/pharmacy/stock/change', {
        drugId: form.drugId,
        type: changeType.value,
        quantity: form.quantity,
        reason: form.reason || (changeType.value === 'IN' ? '采购入库' : '销售出库')
      })
      ElMessage.success(changeType.value === 'IN' ? '入库成功' : '出库成功')
      dialogVisible.value = false
      fetchList()
      logQuery.pageNum = 1
      fetchLogs()
    } catch (e: any) {
      ElMessage.error(e?.response?.data?.message || '操作失败')
    } finally {
      saving.value = false
    }
  })
}

onMounted(() => {
  fetchList()
  fetchLogs()
})
</script>

<style scoped>
.stock-page { padding: 20px; background: #fff; border-radius: 8px; height: 100%; box-sizing: border-box; display: flex; flex-direction: column; overflow-y: auto; }
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.header h2 { margin: 0; color: #303133; }
.filter-bar { display: flex; gap: 12px; align-items: center; margin-bottom: 16px; flex-wrap: wrap; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
.logs { margin-top: 30px; }
.logs h3 { color: #303133; margin: 0 0 12px 0; font-size: 16px; }
.logs .pager { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
