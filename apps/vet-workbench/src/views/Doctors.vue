<template>
  <div class="doctors-page">
    <div class="header">
      <h2>👨‍⚕️ 医生管理</h2>
      <el-button type="primary" @click="openCreate">+ 新增医生</el-button>
    </div>

    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="按姓名搜索" clearable style="width: 220px"
        @keyup.enter="fetchList" @clear="fetchList" />
      <el-select v-model="query.department" placeholder="按科室筛选" clearable style="width: 160px" @change="fetchList">
        <el-option v-for="d in departmentOptions" :key="d" :label="d" :value="d" />
      </el-select>
      <el-button @click="fetchList">查询</el-button>
    </div>

    <!-- 按科室分组展示 -->
    <el-collapse v-model="activeDepartments" v-loading="loading">
      <el-collapse-item v-for="group in groupedDoctors" :key="group.department" :name="group.department">
        <template #title>
          <span class="dept-title">
            🏥 {{ group.department || '未分科' }}
            <el-tag size="small" type="info" style="margin-left: 8px">{{ group.list.length }} 人</el-tag>
          </span>
        </template>

        <el-table :data="group.list" style="width: 100%" stripe border>
          <el-table-column prop="id" label="ID" width="60" />
          <el-table-column prop="realName" label="姓名" width="100" fixed />
          <el-table-column prop="title" label="职称" width="110" />
          <el-table-column prop="licenseNo" label="执业资格证号" width="150" />
          <el-table-column label="专长" width="180">
            <template #default="scope">
              <el-tag v-for="s in scope.row.specialties" :key="s" size="small" style="margin-right: 4px">
                {{ s }}
              </el-tag>
              <span v-if="!scope.row.specialties || scope.row.specialties.length === 0" style="color: #909399">-</span>
            </template>
          </el-table-column>
          <el-table-column label="负责病例" width="100" align="center">
            <template #default="scope">
              <el-tag type="info" size="small">{{ scope.row.caseCount }} 例</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="排班 / 出诊" width="160" align="center">
            <template #default="scope">
              <div>
                <el-tag :type="scope.row.onDutyToday ? 'success' : 'info'" size="small">
                  {{ scope.row.onDutyToday ? '今日出诊' : '今日休息' }}
                </el-tag>
              </div>
              <div style="font-size: 12px; color: #909399; margin-top: 4px">
                今日余号 {{ scope.row.todayRemainSlots }} / {{ scope.row.todayTotalSlots }}，未来 {{ scope.row.upcomingScheduleCount }} 场
              </div>
            </template>
          </el-table-column>
          <el-table-column label="开药 / 处方" width="140" align="center">
            <template #default="scope">
              <div style="font-size: 13px">{{ scope.row.prescriptionRecordCount }} 份病历</div>
              <div style="font-size: 12px; color: #909399">{{ scope.row.prescriptionItemCount }} 条药品</div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160" fixed="right">
            <template #default="scope">
              <el-button type="primary" size="small" @click="openEdit(scope.row)">编辑</el-button>
              <el-button type="danger" size="small" @click="remove(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-collapse-item>
    </el-collapse>

    <el-empty v-if="!loading && list.length === 0" description="暂无医生" />

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="editing ? '编辑医生' : '新增医生'" width="520px">
      <el-form :model="form" label-width="100px" :rules="rules" ref="formRef">
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" placeholder="真实姓名" />
        </el-form-item>
        <el-form-item label="职称">
          <el-input v-model="form.title" placeholder="如 主任医师" />
        </el-form-item>
        <el-form-item label="所属科室">
          <el-select v-model="form.department" placeholder="选择科室" clearable style="width: 100%">
            <el-option v-for="d in departmentOptions" :key="d" :label="d" :value="d" />
          </el-select>
        </el-form-item>
        <el-form-item label="执业证号">
          <el-input v-model="form.licenseNo" placeholder="执业资格证号" />
        </el-form-item>
        <el-form-item label="专长">
          <el-select v-model="form.specialties" multiple filterable allow-create default-first-option
            placeholder="输入或选择专长，可多个" style="width: 100%">
            <el-option v-for="s in specialtyOptions" :key="s" :label="s" :value="s" />
          </el-select>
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

const query = reactive({ keyword: '', department: '' })
const form = reactive({
  realName: '', title: '', licenseNo: '', department: '', specialties: [] as string[]
})

const specialtyOptions = ['内科', '外科', '皮肤科', '影像科', '口腔科', '眼科', '骨科', '传染病科']
const departmentOptions = ['内科', '外科', '皮肤科', '影像科', '口腔科', '眼科', '骨科', '传染病科']

const rules: FormRules = {
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

// 按科室分组
const groupedDoctors = computed(() => {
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
    const res: any = await http.get('/vet/vets/overview', {
      params: { keyword: query.keyword || undefined }
    })
    const data = res?.data ?? res ?? []
    let rows = Array.isArray(data) ? data : []
    // 前端按科室过滤（overview 接口暂不支持科室参数）
    if (query.department) {
      rows = rows.filter((r: any) => (r.department || '未分科') === query.department)
    }
    list.value = rows
    // 默认展开所有科室
    activeDepartments.value = groupedDoctors.value.map(g => g.department)
  } catch (e) {
    ElMessage.error('拉取医生总览失败')
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  editing.value = false
  editingId.value = null
  Object.assign(form, { realName: '', title: '', licenseNo: '', department: '', specialties: [] })
  dialogVisible.value = true
}

const openEdit = (row: any) => {
  editing.value = true
  editingId.value = row.id
  Object.assign(form, {
    realName: row.realName || '',
    title: row.title || '',
    licenseNo: row.licenseNo || '',
    department: row.department || '',
    specialties: row.specialties ? [...row.specialties] : []
  })
  dialogVisible.value = true
}

const save = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      const payload = {
        realName: form.realName,
        title: form.title,
        licenseNo: form.licenseNo,
        department: form.department,
        specialties: form.specialties
      }
      if (editing.value && editingId.value) {
        await http.put(`/vet/vets/${editingId.value}`, payload)
        ElMessage.success('医生已更新')
      } else {
        await http.post('/vet/vets', payload)
        ElMessage.success('医生已创建')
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
  ElMessageBox.confirm(`确认删除医生「${row.realName}」吗？`, '提示', { type: 'warning' })
    .then(async () => {
      try {
        await http.delete(`/vet/vets/${row.id}`)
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
.doctors-page { padding: 20px; background: #fff; border-radius: 8px; height: 100%; box-sizing: border-box; display: flex; flex-direction: column; }
.doctors-page :deep(.el-collapse) { flex: 1; min-height: 0; overflow-y: auto; }
.doctors-page :deep(.el-empty) { flex: 1; }
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.header h2 { margin: 0; color: #303133; }
.toolbar { display: flex; gap: 10px; margin-bottom: 16px; flex-wrap: wrap; }
.dept-title { font-weight: bold; color: #303133; display: flex; align-items: center; }
</style>
