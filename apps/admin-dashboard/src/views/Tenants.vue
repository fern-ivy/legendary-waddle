<template>
  <div class="page-container">
    <h2>🏢 用户与账号管理</h2>
    <el-card shadow="never" class="table-card">
      <div class="toolbar">
        <el-radio-group v-model="roleFilter" size="small" @change="applyFilter">
          <el-radio-button label="ALL">全部</el-radio-button>
          <el-radio-button label="ADMIN">管理员</el-radio-button>
          <el-radio-button label="VET">医生</el-radio-button>
          <el-radio-button label="OWNER">主人</el-radio-button>
        </el-radio-group>
        <span class="count">共 {{ filteredUsers.length }} 个账号</span>
      </div>

      <el-table :data="filteredUsers" style="width: 100%" v-loading="loading"
        :header-cell-style="{ background: '#091021', color: '#fff' }"
        :cell-style="{ background: 'transparent', color: '#c0d0e0', borderColor: 'rgba(255,255,255,0.05)' }">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="登录名" width="140" />
        <el-table-column prop="realName" label="姓名" width="140">
          <template #default="scope">{{ scope.row.realName || '-' }}</template>
        </el-table-column>
        <el-table-column prop="role" label="角色" width="110">
          <template #default="scope">
            <el-tag :type="roleTag(scope.row.role)" size="small">{{ roleText(scope.row.role) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">{{ scope.row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="tenantId" label="租户" width="110" />
        <el-table-column prop="createdAt" label="注册时间">
          <template #default="scope">{{ fmtTime(scope.row.createdAt) }}</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

const users = ref<any[]>([])
const roleFilter = ref('ALL')
const loading = ref(false)

const roleText = (r: string) => ({ ADMIN: '管理员', VET: '医生', OWNER: '主人' } as Record<string, string>)[r] || r
const roleTag = (r: string) => ({ ADMIN: 'danger', VET: 'warning', OWNER: 'info' } as Record<string, string>)[r] || 'info'

const filteredUsers = computed(() => {
  if (roleFilter.value === 'ALL') return users.value
  return users.value.filter((u) => u.role === roleFilter.value)
})

const applyFilter = () => {}

const fmtTime = (t: string) => {
  if (!t) return '-'
  return String(t).replace('T', ' ').substring(0, 19)
}

const fetchUsers = async () => {
  loading.value = true
  try {
    const res: any = await http.get('/user/admin/stats')
    if (res.code === 0) {
      users.value = res.data?.users || []
    } else {
      ElMessage.error(res.message || '数据加载失败')
    }
  } catch (e) {
    ElMessage.error('后端服务未启动或网络错误')
  } finally {
    loading.value = false
  }
}

onMounted(fetchUsers)
</script>

<style scoped>
.page-container { padding: 30px; }
h2 { color: #00a2ff; margin-bottom: 20px; }
.table-card { background: rgba(255,255,255,0.03); border: 1px solid rgba(0, 162, 255, 0.2); }
.toolbar { display: flex; align-items: center; gap: 20px; margin-bottom: 16px; }
.count { color: #889fbb; font-size: 13px; }
</style>
