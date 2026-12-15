<template>
  <div class="pet-manage-page">
    <div class="header">
      <h2>🐾 宠物管理</h2>
      <p>全院在册宠物档案，支持按主人/宠物名检索、按治疗医生筛选</p>
    </div>

    <div class="toolbar">
      <el-tag v-if="query.ownerId" closable type="primary" effect="light" size="large" @close="clearOwnerFilter">
        主人：{{ ownerName || `#${query.ownerId}` }}
      </el-tag>
      <el-input v-model="query.keyword" placeholder="按宠物名或主人名/账号搜索" clearable style="width: 240px"
        @keyup.enter="onSearch" @clear="onSearch" />
      <el-select v-model="query.vetId" placeholder="按治疗医生筛选（全部）" clearable filterable
        style="width: 220px" @change="onSearch">
        <el-option v-for="v in vets" :key="v.id" :label="v.realName" :value="v.id" />
      </el-select>
      <el-button type="primary" @click="onSearch">查询</el-button>
      <el-button @click="onReset">重置</el-button>
    </div>

    <el-table :data="list" style="width: 100%" stripe border v-loading="loading">
      <el-table-column label="宠物" width="140">
        <template #default="scope">
          <span class="pet-name">{{ scope.row.name }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="species" label="物种" width="80" />
      <el-table-column prop="breed" label="品种" width="120">
        <template #default="scope">{{ scope.row.breed || '—' }}</template>
      </el-table-column>
      <el-table-column label="性别" width="70">
        <template #default="scope">
          <el-tag size="small" :type="scope.row.gender === 'M' ? 'primary' : 'danger'" effect="plain">
            {{ scope.row.gender === 'M' ? '公' : '母' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="年龄" width="90">
        <template #default="scope">{{ ageText(scope.row.birthDate) }}</template>
      </el-table-column>
      <el-table-column prop="weightKg" label="体重(kg)" width="90">
        <template #default="scope">{{ scope.row.weightKg ?? '—' }}</template>
      </el-table-column>
      <el-table-column prop="ownerName" label="主人" width="120" />
      <el-table-column label="操作" width="130">
        <template #default="scope">
          <el-button type="primary" size="small" @click="openRecords(scope.row)">
            查看病历
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination background layout="prev, pager, next, total" :total="total"
        :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPageChange" />
    </div>

    <!-- 宠物过往病历抽屉 -->
    <el-drawer v-model="drawerVisible" :title="`📜 ${currentPet?.name || ''} 的过往病历`" size="55%">
      <div v-loading="recLoading">
        <div class="rec-summary" v-if="recTotal > 0">共 {{ recTotal }} 条病历</div>
        <el-empty v-if="!recLoading && records.length === 0" description="该宠物暂无病历记录" />

        <div class="record-card" v-for="rec in records" :key="rec.id">
          <div class="record-head">
            <span class="rec-time">🕐 {{ formatTime(rec.createdAt) }}</span>
            <span class="rec-vet">🩺 {{ rec.vetName || vetNameOf(rec.vetId) }}</span>
          </div>
          <div class="rec-row"><b>主诉：</b>{{ rec.chiefComplaint || '—' }}</div>
          <div class="rec-row"><b>诊断：</b>{{ rec.diagnosis || '—' }}</div>
          <div class="rec-row" v-if="rec.prescription"><b>处方：</b>{{ rec.prescription }}</div>
          <div class="rec-row" v-if="rec.prescriptionItems && rec.prescriptionItems.length">
            <b>用药明细：</b>
            <span v-for="it in rec.prescriptionItems" :key="it.id" class="rx-item">
              {{ it.drugName || it.drugId }} × {{ it.quantity || 1 }}{{ it.dosage ? `（${it.dosage}）` : '' }}
            </span>
          </div>
        </div>

        <div class="pager" v-if="recTotal > recQuery.pageSize">
          <el-pagination background layout="prev, pager, next" :total="recTotal"
            :page-size="recQuery.pageSize" :current-page="recQuery.pageNum"
            @current-change="onRecPageChange" />
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { http } from '@petclinic/shared'

const route = useRoute()

const list = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const vets = ref<any[]>([])

const query = ref({
  pageNum: 1, pageSize: 10, keyword: '',
  vetId: null as number | null,
  ownerId: null as number | null
})
const ownerName = ref('')

// 病历抽屉
const drawerVisible = ref(false)
const currentPet = ref<any>(null)
const records = ref<any[]>([])
const recTotal = ref(0)
const recLoading = ref(false)
const recQuery = ref({ pageNum: 1, pageSize: 10 })
const vetNameCache = ref<Record<number, string>>({})

const fetchList = async () => {
  loading.value = true
  try {
    const res: any = await http.get('/pet/pets', {
      params: {
        pageNum: query.value.pageNum,
        pageSize: query.value.pageSize,
        keyword: query.value.keyword || undefined,
        vetId: query.value.vetId ?? undefined,
        ownerId: query.value.ownerId ?? undefined,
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

const fetchVets = async () => {
  try {
    const res: any = await http.get('/vet/vets', { params: { pageNum: 1, pageSize: 100 } })
    vets.value = res?.data?.records || res?.records || []
    const map: Record<number, string> = {}
    vets.value.forEach((v: any) => { map[v.id] = v.realName })
    vetNameCache.value = map
  } catch (e) {
    // 医生列表加载失败不阻断页面
  }
}

const onSearch = () => {
  query.value.pageNum = 1
  fetchList()
}

const onReset = () => {
  query.value.keyword = ''
  query.value.vetId = null
  query.value.ownerId = null
  ownerName.value = ''
  onSearch()
}

/** 清除主人筛选（关闭筛选标签） */
const clearOwnerFilter = () => {
  query.value.ownerId = null
  ownerName.value = ''
  onSearch()
}

const onPageChange = (p: number) => {
  query.value.pageNum = p
  fetchList()
}

const openRecords = (pet: any) => {
  currentPet.value = pet
  recQuery.value.pageNum = 1
  drawerVisible.value = true
  fetchRecords()
}

/** 从用户管理带 ownerId 跳来时，按主人筛选其名下宠物（不自动打开病历） */
const applyQueryOwner = () => {
  const ownerId = route.query.ownerId
  if (!ownerId) return
  query.value.ownerId = Number(ownerId)
  ownerName.value = String(route.query.ownerName || '')
  query.value.pageNum = 1
}

onMounted(() => {
  applyQueryOwner()
  fetchList()
  fetchVets()
})

const fetchRecords = async () => {
  if (!currentPet.value) return
  recLoading.value = true
  try {
    const res: any = await http.get('/record/records', {
      params: {
        petId: currentPet.value.id,
        pageNum: recQuery.value.pageNum,
        pageSize: recQuery.value.pageSize,
      }
    })
    records.value = res?.data?.records || res?.records || []
    recTotal.value = Number(res?.data?.total ?? res?.total ?? records.value.length)
  } catch (e) {
    records.value = []
    recTotal.value = 0
  } finally {
    recLoading.value = false
  }
}

const onRecPageChange = (p: number) => {
  recQuery.value.pageNum = p
  fetchRecords()
}

const vetNameOf = (vetId: number) => vetNameCache.value[vetId] || `医生 #${vetId}`

const formatTime = (t?: string) => (t || '').replace('T', ' ').slice(0, 16)

const ageText = (birth?: string) => {
  if (!birth) return '—'
  const b = new Date(birth)
  const now = new Date()
  let months = (now.getFullYear() - b.getFullYear()) * 12 + (now.getMonth() - b.getMonth())
  if (months < 0) months = 0
  if (months < 12) return `${months}个月`
  const y = Math.floor(months / 12)
  const m = months % 12
  return m > 0 ? `${y}岁${m}个月` : `${y}岁`
}

</script>

<style scoped>
.pet-manage-page { padding: 20px; }
.header h2 { margin: 0 0 6px 0; color: #303133; }
.header p { margin: 0 0 16px 0; color: #909399; font-size: 13px; }
.toolbar { display: flex; gap: 12px; align-items: center; margin-bottom: 16px; }
.pet-name { font-weight: bold; color: #303133; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }

.rec-summary { color: #909399; font-size: 13px; margin-bottom: 12px; }
.record-card {
  border: 1px solid #ebeef5; border-radius: 8px; padding: 14px 16px;
  margin-bottom: 12px; background: #fafbfc;
}
.record-head { display: flex; gap: 18px; margin-bottom: 10px; font-size: 13px; color: #606266; }
.rec-vet { font-weight: bold; }
.rec-row { font-size: 13px; color: #303133; line-height: 1.8; }
.rec-row b { color: #909399; font-weight: normal; }
.rx-item { display: inline-block; background: #f0f9eb; border: 1px solid #e1f3d8; border-radius: 4px; padding: 0 8px; margin: 2px 6px 2px 0; font-size: 12px; }
</style>
