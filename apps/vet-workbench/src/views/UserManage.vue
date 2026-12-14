<template>
  <div class="user-manage-page">
    <div class="header">
      <h2>👥 用户管理</h2>
      <p>注册主人账号与名下宠物，点击宠物名跳转到宠物管理查看该主人的宠物列表</p>
    </div>

    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="按主人姓名/账号搜索" clearable style="width: 240px"
        @keyup.enter="onSearch" @clear="onSearch" />
      <el-button type="primary" @click="onSearch">查询</el-button>
    </div>

    <el-table :data="list" style="width: 100%" stripe border v-loading="loading">
      <el-table-column prop="username" label="账号" width="120" />
      <el-table-column label="姓名" width="110">
        <template #default="scope">{{ scope.row.realName || '—' }}</template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" width="140">
        <template #default="scope">{{ scope.row.phone || '—' }}</template>
      </el-table-column>
      <el-table-column label="名下宠物" min-width="300">
        <template #default="scope">
          <template v-if="scope.row.pets && scope.row.pets.length">
            <el-tag v-for="p in scope.row.pets" :key="p.id" class="pet-tag" type="success" effect="plain"
              @click="goOwnerPets(scope.row)">
              🐾 {{ p.name }}（{{ p.species }}）
            </el-tag>
          </template>
          <span v-else class="no-pet">暂无宠物</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="scope">
          <el-tag size="small" :type="scope.row.status === 1 ? 'success' : 'danger'">
            {{ scope.row.status === 1 ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="170">
        <template #default="scope">{{ formatTime(scope.row.createdAt) }}</template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination background layout="prev, pager, next, total" :total="total"
        :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPageChange" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { http } from '@petclinic/shared'

const router = useRouter()
const list = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const query = ref({ pageNum: 1, pageSize: 10, keyword: '' })

const fetchList = async () => {
  loading.value = true
  try {
    const res: any = await http.get('/user/admin/users', {
      params: {
        pageNum: query.value.pageNum,
        pageSize: query.value.pageSize,
        keyword: query.value.keyword || undefined
      }
    })
    list.value = res?.data?.records || res?.records || []
    total.value = Number(res?.data?.total ?? res?.total ?? 0)
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

const onSearch = () => {
  query.value.pageNum = 1
  fetchList()
}

const onPageChange = (p: number) => {
  query.value.pageNum = p
  fetchList()
}

/** 跳到宠物管理，按该主人筛选出其名下宠物列表 */
const goOwnerPets = (row: any) => {
  router.push({
    path: '/pets',
    query: { ownerId: String(row.id), ownerName: row.realName || row.username || '' }
  })
}

const formatTime = (t?: string) => (t || '').replace('T', ' ').slice(0, 16)

onMounted(fetchList)
</script>

<style scoped>
.user-manage-page { padding: 20px; }
.header h2 { margin: 0 0 6px 0; color: #303133; }
.header p { margin: 0 0 16px 0; color: #909399; font-size: 13px; }
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; }
.pet-tag { cursor: pointer; margin: 2px 8px 2px 0; }
.pet-tag:hover { color: #409eff; border-color: #409eff; }
.no-pet { color: #c0c4cc; font-size: 13px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
