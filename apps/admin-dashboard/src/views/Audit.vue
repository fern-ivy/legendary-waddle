<template>
  <div class="page-container">
    <h2>📜 全局审计日志</h2>
    <el-card shadow="never" class="table-card">
      <div v-loading="loading">
        <el-empty v-if="!loading && logs.length === 0" description="暂无审计日志" />

        <el-timeline v-else>
          <el-timeline-item
            v-for="log in logs"
            :key="log.id"
            :timestamp="fmtTime(log.createdAt)"
            :type="actionType(log.action)"
            placement="top"
            color="#00a2ff"
          >
            <div class="log-content">
              <span class="operator">{{ log.operatorRole }} #{{ log.operatorId }}</span>
              <span class="action">{{ actionText(log.action) }} · {{ log.resource }}</span>
            </div>
          </el-timeline-item>
        </el-timeline>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

const logs = ref<any[]>([])
const loading = ref(false)

const actionText = (a: string) => {
  const map: Record<string, string> = {
    CREATE_RECORD: '创建病历',
    VIEW_RECORD: '查看病历',
    UPDATE_RECORD: '更新病历',
    UPDATE_PRESCRIPTION: '更新处方',
    EXPORT: '导出数据'
  }
  return map[a] || a
}

const actionType = (a: string) => {
  const map: Record<string, string> = {
    CREATE_RECORD: 'primary',
    VIEW_RECORD: 'primary',
    UPDATE_RECORD: 'warning',
    EXPORT: 'danger'
  }
  return map[a] || 'info'
}

const fmtTime = (t: string) => {
  if (!t) return '-'
  return String(t).replace('T', ' ').substring(0, 19)
}

const fetchLogs = async () => {
  loading.value = true
  try {
    const res: any = await http.get('/record/audit-logs', { params: { limit: 100 } })
    if (res.code === 0) {
      logs.value = res.data || []
    } else {
      ElMessage.error(res.message || '数据加载失败')
    }
  } catch (e) {
    ElMessage.error('后端服务未启动或网络错误')
  } finally {
    loading.value = false
  }
}

onMounted(fetchLogs)
</script>

<style scoped>
.page-container { padding: 30px; }
h2 { color: #00a2ff; margin-bottom: 30px; }
.table-card { background: rgba(255,255,255,0.03); border: 1px solid rgba(0, 162, 255, 0.2); padding: 20px; }
.log-content { display: flex; gap: 15px; font-size: 14px; }
.operator { color: #fff; font-weight: bold; }
.action { color: #889fbb; }
:deep(.el-timeline-item__timestamp) { color: #889fbb; }
</style>
