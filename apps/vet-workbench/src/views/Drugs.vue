<template>
  <div class="drugs-page">
    <div class="header">
      <h2>💊 药品登记</h2>
      <el-button type="primary" @click="openCreate">+ 登记药品</el-button>
    </div>

    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="按药品名/厂家搜索" clearable style="width: 220px"
        @keyup.enter="onSearch" @clear="onSearch" />
      <el-select v-model="query.department" placeholder="按科室筛选" clearable style="width: 150px" @change="onSearch">
        <el-option v-for="d in departmentOptions" :key="d" :label="d" :value="d" />
      </el-select>
      <el-checkbox v-model="query.lowStockOnly" @change="onSearch">只看低库存</el-checkbox>
      <el-button @click="onSearch">查询</el-button>
    </div>

    <!-- 按科室分组展示 -->
    <el-collapse v-model="activeDepartments" v-loading="loading">
      <el-collapse-item v-for="group in groupedDrugs" :key="group.department" :name="group.department">
        <template #title>
          <span class="dept-title">
            🏥 {{ group.department || '未分科' }}
            <el-tag size="small" type="info" style="margin-left: 8px">{{ group.list.length }} 种</el-tag>
          </span>
        </template>

        <el-table :data="pagedList(group)" style="width: 100%" stripe border>
          <el-table-column prop="drugName" label="药品名" width="180" />
          <el-table-column prop="spec" label="规格" width="130" />
          <el-table-column prop="manufacturer" label="厂家" width="160" />
          <el-table-column prop="category" label="分类" width="100" />
          <el-table-column prop="unit" label="单位" width="70" />
          <el-table-column prop="price" label="单价" width="90">
            <template #default="scope">{{ scope.row.price != null ? '¥' + scope.row.price : '-' }}</template>
          </el-table-column>
          <el-table-column label="库存" width="110">
            <template #default="scope">
              <el-tag :type="scope.row.lowStock ? 'danger' : 'success'" effect="plain">
                {{ scope.row.stock }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="warningStock" label="预警阈值" width="90" />
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="scope">
              <el-button type="primary" size="small" @click="openEdit(scope.row)">编辑</el-button>
              <el-button type="danger" size="small" @click="remove(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <!-- 每个科室组独立翻页，每组最多 8 条 -->
        <div class="group-pager" v-if="group.list.length > PER_GROUP">
          <el-pagination size="small" background layout="prev, pager, next" :total="group.list.length"
            :page-size="PER_GROUP" :current-page="groupPage(group)"
            @current-change="(p: number) => onGroupPage(group, p)" />
        </div>
      </el-collapse-item>
    </el-collapse>

    <el-empty v-if="!loading && list.length === 0" description="暂无药品" />

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="editing ? '编辑药品' : '登记药品'" width="560px">
      <el-form :model="form" label-width="100px" :rules="rules" ref="formRef">
        <el-form-item label="药品名" prop="drugName">
          <el-input v-model="form.drugName" placeholder="药品通用名" />
        </el-form-item>
        <el-form-item label="规格">
          <el-input v-model="form.spec" placeholder="如 250mg*30片" />
        </el-form-item>
        <el-form-item label="厂家">
          <el-input v-model="form.manufacturer" placeholder="生产厂家" />
        </el-form-item>
        <el-form-item label="批准文号">
          <el-input v-model="form.approvalNo" placeholder="国药准字..." />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.category" placeholder="选择分类" clearable style="width: 100%">
            <el-option v-for="c in categoryOptions" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属科室">
          <el-select v-model="form.department" placeholder="选择科室" clearable style="width: 100%">
            <el-option v-for="d in departmentOptions" :key="d" :label="d" :value="d" />
          </el-select>
        </el-form-item>
        <el-form-item label="单位">
          <el-input v-model="form.unit" placeholder="如 盒/瓶/支" />
        </el-form-item>
        <el-form-item label="单价">
          <el-input-number v-model="form.price" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="初始库存" prop="stock">
          <el-input-number v-model="form.stock" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="预警阈值">
          <el-input-number v-model="form.warningStock" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { http } from '@petclinic/shared'

const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editing = ref(false)
const editingId = ref<number | null>(null)
const list = ref<any[]>([])
const formRef = ref<FormInstance>()
const activeDepartments = ref<string[]>([])

const categoryOptions = ['抗生素', '驱虫药', '疫苗', '皮肤用药', '肠胃用药', '营养保健', '其他']
const departmentOptions = ['内科', '外科', '皮肤科', '影像科', '口腔科', '眼科', '骨科', '传染病科', '药房']

const query = reactive({ keyword: '', department: '', lowStockOnly: false })
// 每个科室组每页显示的药品数
const PER_GROUP = 8
// 各科室组当前页码（key 为科室名）
const pageMap = reactive<Record<string, number>>({})
const form = reactive({
  drugName: '', spec: '', manufacturer: '', approvalNo: '', category: '', department: '',
  unit: '盒', price: null as number | null, stock: 0, warningStock: 10, remark: ''
})

const rules: FormRules = {
  drugName: [{ required: true, message: '请输入药品名', trigger: 'blur' }],
  stock: [{ required: true, message: '请输入初始库存', trigger: 'blur' }]
}

// 按科室分组
const groupedDrugs = computed(() => {
  const map = new Map<string, any[]>()
  for (const row of list.value) {
    const dept = row.department || '未分科'
    if (!map.has(dept)) map.set(dept, [])
    map.get(dept)!.push(row)
  }
  return Array.from(map.entries()).map(([department, rows]) => ({ department, list: rows }))
})

const fetchList = async () => {
  loading.value = true
  try {
    const res: any = await http.get('/pharmacy/drugs', {
      params: {
        keyword: query.keyword || undefined,
        department: query.department || undefined,
        lowStockOnly: query.lowStockOnly || undefined,
        pageNum: 1,
        pageSize: 500
      }
    })
    let rows: any[] = res?.data?.records || res?.records || []
    list.value = rows
    Object.keys(pageMap).forEach(k => (pageMap[k] = 1))
    activeDepartments.value = groupedDrugs.value.map(g => g.department)
  } catch (e) {
    ElMessage.error('拉取药品列表失败')
  } finally {
    loading.value = false
  }
}

// 某科室组当前页对应的数据切片
const pagedList = (g: any) => {
  const p = pageMap[g.department] || 1
  return g.list.slice((p - 1) * PER_GROUP, p * PER_GROUP)
}
const groupPage = (g: any) => pageMap[g.department] || 1
const onGroupPage = (g: any, p: number) => {
  pageMap[g.department] = p
}

const onSearch = () => {
  fetchList()
}

const openCreate = () => {
  editing.value = false
  editingId.value = null
  Object.assign(form, {
    drugName: '', spec: '', manufacturer: '', approvalNo: '', category: '', department: '',
    unit: '盒', price: null, stock: 0, warningStock: 10, remark: ''
  })
  dialogVisible.value = true
}

const openEdit = (row: any) => {
  editing.value = true
  editingId.value = row.id
  Object.assign(form, {
    drugName: row.drugName || '',
    spec: row.spec || '',
    manufacturer: row.manufacturer || '',
    approvalNo: row.approvalNo || '',
    category: row.category || '',
    department: row.department || '',
    unit: row.unit || '盒',
    price: row.price ?? null,
    stock: row.stock ?? 0,
    warningStock: row.warningStock ?? 10,
    remark: row.remark || ''
  })
  dialogVisible.value = true
}

const save = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      if (editing.value && editingId.value) {
        await http.put(`/pharmacy/drugs/${editingId.value}`, {
          drugName: form.drugName,
          spec: form.spec,
          manufacturer: form.manufacturer,
          approvalNo: form.approvalNo,
          category: form.category,
          department: form.department,
          unit: form.unit,
          price: form.price,
          warningStock: form.warningStock,
          remark: form.remark
        })
        ElMessage.success('药品已更新')
      } else {
        await http.post('/pharmacy/drugs', {
          drugName: form.drugName,
          spec: form.spec,
          manufacturer: form.manufacturer,
          approvalNo: form.approvalNo,
          category: form.category,
          department: form.department,
          unit: form.unit,
          price: form.price,
          stock: form.stock,
          warningStock: form.warningStock,
          remark: form.remark
        })
        ElMessage.success('药品已登记')
      }
      dialogVisible.value = false
      fetchList()
    } catch (e: any) {
      ElMessage.error(e?.response?.data?.message || '保存失败')
    } finally {
      saving.value = false
    }
  })
}

const remove = (row: any) => {
  ElMessageBox.confirm(`确认删除药品「${row.drugName}」吗？`, '提示', { type: 'warning' })
    .then(async () => {
      try {
        await http.delete(`/pharmacy/drugs/${row.id}`)
        ElMessage.success('已删除')
        fetchList()
      } catch (e: any) {
        ElMessage.error(e?.response?.data?.message || '删除失败')
      }
    })
    .catch(() => {})
}

onMounted(fetchList)
</script>

<style scoped>
.drugs-page { padding: 20px; background: #fff; border-radius: 8px; height: 100%; box-sizing: border-box; display: flex; flex-direction: column; }
.drugs-page :deep(.el-collapse) { flex: 1; min-height: 0; overflow-y: auto; }
.drugs-page :deep(.el-empty) { flex: 1; }
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.header h2 { margin: 0; color: #303133; }
.toolbar { display: flex; gap: 10px; align-items: center; margin-bottom: 16px; flex-wrap: wrap; }
.dept-title { font-weight: bold; color: #303133; display: flex; align-items: center; }
.group-pager { margin-top: 10px; display: flex; justify-content: flex-end; }
</style>
