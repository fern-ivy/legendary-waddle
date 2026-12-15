<template>
  <div class="orders-page">
    <div class="header">
      <h1>💳 我的订单与开单记录</h1>
      <p>统一查看预约订单、处方单与检查单</p>
    </div>

    <el-tabs v-model="activeTab" class="orders-tabs">
      <!-- Tab 1：预约订单 -->
      <el-tab-pane label="预约订单" name="orders">
        <div v-if="loadingOrders" class="loading-box">
          <el-skeleton :rows="4" animated />
        </div>
        <el-empty v-else-if="orders.length === 0" description="暂无预约订单，快去预约挂号吧">
          <el-button type="primary" @click="$router.push('/home/booking')">去预约</el-button>
        </el-empty>
        <div v-else class="card-list">
          <div class="doc-card" v-for="o in orders" :key="o.id">
            <div class="doc-head">
              <span class="d-no">单号：{{ o.appointmentNo }}</span>
              <el-tag :type="statusType(o.status)" size="small">{{ statusText(o.status) }}</el-tag>
            </div>
            <div class="doc-body">
              <div class="d-item"><span class="d-label">就诊宠物</span><span class="d-value">{{ petName(o.petId) }}</span></div>
              <div class="d-item"><span class="d-label">医生</span><span class="d-value">{{ vetName(o.vetId) }}</span></div>
              <div class="d-item"><span class="d-label">就诊时段</span><span class="d-value">{{ fmtTime2(o.scheduleStart) }}</span></div>
              <div class="d-item"><span class="d-label">下单时间</span><span class="d-value">{{ fmtTime2(o.createdAt) }}</span></div>
              <div class="d-item" v-if="o.paidAt"><span class="d-label">支付时间</span><span class="d-value">{{ fmtTime2(o.paidAt) }}</span></div>
            </div>
            <div class="doc-foot">
              <el-button v-if="o.status === 'PENDING_PAY'" type="primary" size="small" :loading="payingId === o.id" @click="handlePay(o)">去支付</el-button>
              <el-button v-if="o.status === 'PENDING_PAY'" type="danger" plain size="small" :loading="cancellingId === o.id" @click="handleCancel(o)">取消预约</el-button>
              <el-button v-if="o.status === 'PAID'" size="small" @click="$router.push('/home/records')">查看病历</el-button>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- Tab 2：处方单 -->
      <el-tab-pane label="处方单" name="prescriptions">
        <div v-if="loadingRx" class="loading-box">
          <el-skeleton :rows="4" animated />
        </div>
        <el-empty v-else-if="prescriptions.length === 0" description="暂无处方单" />
        <div v-else class="card-list">
          <div class="doc-card" v-for="(p, idx) in prescriptions" :key="idx">
            <div class="doc-head">
              <span class="d-no">处方 · {{ petName(p.petId) }}</span>
              <el-tag type="success" size="small" effect="plain">已开方</el-tag>
            </div>
            <div class="doc-body">
              <div class="d-item"><span class="d-label">医生</span><span class="d-value">{{ vetName(p.vetId) }}</span></div>
              <div class="d-item"><span class="d-label">开方时间</span><span class="d-value">{{ fmtTime2(p.createdAt) }}</span></div>
              <div class="d-item full" v-if="p.diagnosis"><span class="d-label">诊断</span><span class="d-value">{{ p.diagnosis }}</span></div>
              <div class="d-item full" v-if="p.prescriptionText"><span class="d-label">处理意见</span><span class="d-value">{{ p.prescriptionText }}</span></div>
            </div>
            <!-- 处方明细表 -->
            <div class="rx-table" v-if="p.items && p.items.length > 0">
              <el-table :data="p.items" size="small" border>
                <el-table-column prop="drugName" label="药品" />
                <el-table-column prop="dosage" label="剂量" width="120" />
                <el-table-column prop="usage" label="用法" />
              </el-table>
            </div>
          </div>
        </div>
      </el-tab-pane>

      <!-- Tab 3：检查单 -->
      <el-tab-pane label="检查单" name="labs">
        <div v-if="loadingLabs" class="loading-box">
          <el-skeleton :rows="4" animated />
        </div>
        <el-empty v-else-if="labs.length === 0" description="暂无检查单" />
        <div v-else class="card-list">
          <div class="doc-card" v-for="l in labs" :key="l.id">
            <div class="doc-head">
              <span class="d-no">{{ petName(l.petId) }} · {{ l.reportType }}</span>
              <el-tag type="primary" size="small" effect="plain">检查报告</el-tag>
            </div>
            <div class="doc-body">
              <div class="d-item"><span class="d-label">检查时间</span><span class="d-value">{{ fmtTime2(l.createdAt) }}</span></div>
              <div class="d-item"><span class="d-label">报告类型</span><span class="d-value">{{ l.reportType }}</span></div>
              <div class="d-item full" v-if="l.content"><span class="d-label">报告内容</span><span class="d-value pre-wrap">{{ l.content }}</span></div>
              <div class="d-item full" v-if="l.attachmentUrl">
                <span class="d-label">附件</span>
                <a class="d-value link" :href="l.attachmentUrl" target="_blank" rel="noopener">查看附件 ↗</a>
              </div>
            </div>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { http } from '@petclinic/shared'

const activeTab = ref('orders')

const loadingOrders = ref(false)
const loadingRx = ref(false)
const loadingLabs = ref(false)

const orders = ref<any[]>([])
const prescriptions = ref<any[]>([])
const labs = ref<any[]>([])

const pets = ref<any[]>([])
const vetMap = ref<Record<number, any>>({})
const payingId = ref<number | null>(null)
const cancellingId = ref<number | null>(null)

// ---- 预约订单 ----
const fetchOrders = async () => {
  loadingOrders.value = true
  try {
    const res: any = await http.get('/appointment/appointments/mine', {
      params: { pageNum: 1, pageSize: 50 },
    })
    if (res.code === 0) {
      const list: any[] = res.data?.records || []
      // 有效订单排前面，取消的沉底；组内按下单时间倒序，避免新取消单把有效单挤下去
      const rank = (s: string) =>
        s === 'CANCELLED' ? 2 : s === 'DONE' ? 1 : 0
      list.sort((a, b) => {
        const r = rank(a.status) - rank(b.status)
        return r !== 0 ? r : (b.createdAt || '').localeCompare(a.createdAt || '')
      })
      orders.value = list
    } else {
      orders.value = []
    }
  } catch (e) {
    orders.value = []
  } finally {
    loadingOrders.value = false
  }
}

// ---- 处方单（病历 + 处方明细，按名下所有宠物聚合）----
const fetchPrescriptions = async () => {
  loadingRx.value = true
  const list: any[] = []
  try {
    for (const pet of pets.value) {
      const res: any = await http.get('/record/records', {
        params: { petId: pet.id, pageNum: 1, pageSize: 50 },
      })
      if (res.code === 0) {
        ;(res.data?.records || []).forEach((rec: any) => {
          // 只收录有处方内容或处方明细的病历
          if ((rec.prescriptionItems && rec.prescriptionItems.length > 0) || rec.prescription) {
            list.push({
              petId: rec.petId,
              vetId: rec.vetId,
              diagnosis: rec.diagnosis || '',
              prescriptionText: rec.prescription || '',
              items: rec.prescriptionItems || [],
              createdAt: rec.createdAt,
            })
          }
        })
      }
    }
    // 按开方时间倒序
    list.sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''))
    prescriptions.value = list
  } catch (e) {
    prescriptions.value = []
  } finally {
    loadingRx.value = false
  }
}

// ---- 检查单（新接口，按名下所有宠物聚合）----
const fetchLabs = async () => {
  loadingLabs.value = true
  const list: any[] = []
  try {
    for (const pet of pets.value) {
      const res: any = await http.get('/record/lab-reports', {
        params: { petId: pet.id, pageNum: 1, pageSize: 50 },
      })
      if (res.code === 0) {
        list.push(...(res.data?.records || []))
      }
    }
    list.sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''))
    labs.value = list
  } catch (e) {
    labs.value = []
  } finally {
    loadingLabs.value = false
  }
}

// ---- 基础数据 ----
const fetchPets = async () => {
  try {
    const res: any = await http.get('/pet/pets', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code === 0) {
      pets.value = res.data?.records || []
    }
  } catch (e) {
    // 失败静默
  }
}

const fetchVets = async () => {
  try {
    const res: any = await http.get('/vet/vets', { params: { pageNum: 1, pageSize: 50 } })
    if (res.code === 0) {
      const map: Record<number, any> = {}
      ;(res.data?.records || []).forEach((v: any) => (map[v.id] = v))
      vetMap.value = map
    }
  } catch (e) {
    // 失败静默
  }
}

// ---- 支付 / 取消（复用预约逻辑）----
const handlePay = async (o: any) => {
  try {
    await ElMessageBox.confirm(
      `确认支付「${petName(o.petId)} · ${vetName(o.vetId)} · ${fmtTime2(o.scheduleStart)}」的预约费用吗？`,
      '支付确认',
      { confirmButtonText: '确认支付', cancelButtonText: '再想想', type: 'info' }
    )
  } catch (e) {
    return
  }
  payingId.value = o.id
  try {
    const res: any = await http.post(`/appointment/appointments/${o.id}/pay`)
    if (res.code === 0) {
      ElMessage.success('支付成功，请按时到院就诊')
      await fetchOrders()
    } else {
      ElMessage.error(res.message || '支付失败')
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '支付失败，请稍后重试')
  } finally {
    payingId.value = null
  }
}

const handleCancel = async (o: any) => {
  try {
    await ElMessageBox.confirm(
      `确定取消预约「${petName(o.petId)} · ${vetName(o.vetId)} · ${fmtTime2(o.scheduleStart)}」吗？取消后号源将释放。`,
      '取消预约',
      { confirmButtonText: '确认取消', cancelButtonText: '再想想', type: 'warning' }
    )
  } catch (e) {
    return
  }
  cancellingId.value = o.id
  try {
    const res: any = await http.post(`/appointment/appointments/${o.id}/cancel`)
    if (res.code === 0) {
      ElMessage.success('预约已取消，号源已释放')
      await fetchOrders()
    } else {
      ElMessage.error(res.message || '取消失败')
    }
  } catch (e: any) {
    ElMessage.error('取消失败，请稍后重试')
  } finally {
    cancellingId.value = null
  }
}

// ---- 工具 ----
const vetName = (vetId: number) => vetMap.value[vetId]?.realName || `医生 #${vetId}`
const petName = (petId: number) => pets.value.find((p) => p.id === petId)?.name || `宠物 #${petId}`

const fmtTime = (t: string) => {
  if (!t) return ''
  const d = new Date(t)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
const fmtTime2 = (t: string) => (t ? fmtTime(t) : '--')

const statusText = (s: string) => {
  const map: Record<string, string> = {
    PENDING_PAY: '待支付', PAID: '已支付', CHECKED_IN: '已签到',
    IN_PROGRESS: '就诊中', DONE: '已完成', CANCELLED: '已取消',
  }
  return map[s] || s
}
const statusType = (s: string): any => {
  const map: Record<string, any> = {
    PENDING_PAY: 'warning', PAID: 'success', CHECKED_IN: 'primary',
    IN_PROGRESS: 'primary', DONE: 'info', CANCELLED: 'info',
  }
  return map[s] || 'info'
}

onMounted(async () => {
  await Promise.all([fetchPets(), fetchVets()])
  await Promise.all([fetchOrders(), fetchPrescriptions(), fetchLabs()])
})
</script>

<style scoped>
.orders-page { padding: 30px 40px; max-width: 960px; margin: 0 auto; }
.header { margin-bottom: 20px; }
.header h1 { font-size: 26px; color: #303133; margin: 0 0 6px 0; }
.header p { color: #909399; margin: 0; }

.orders-tabs { margin-top: 4px; }
.loading-box { background: #fff; padding: 24px; border-radius: 12px; }

.card-list { display: flex; flex-direction: column; gap: 16px; padding-top: 4px; }

.doc-card {
  background: #fff; border: 1px solid #ebeef5; border-radius: 12px;
  padding: 16px 20px; box-shadow: 0 4px 12px rgba(0,0,0,0.03);
  transition: all 0.3s;
}
.doc-card:hover { box-shadow: 0 8px 24px rgba(46,134,193,0.08); border-color: #AED6F1; }

.doc-head {
  display: flex; align-items: center; justify-content: space-between;
  padding-bottom: 12px; border-bottom: 1px solid #E8F8F2; margin-bottom: 12px;
}
.d-no { color: #909399; font-size: 13px; }

.doc-body { display: flex; flex-wrap: wrap; gap: 16px 32px; }
.d-item { display: flex; flex-direction: column; gap: 2px; }
.d-item.full { width: 100%; }
.d-label { font-size: 12px; color: #909399; }
.d-value { font-size: 14px; color: #303133; font-weight: 500; }
.d-value.pre-wrap { white-space: pre-wrap; font-weight: normal; line-height: 1.7; }
.d-value.link { color: #2E86C1; text-decoration: none; }
.d-value.link:hover { text-decoration: underline; }

.doc-foot { display: flex; gap: 10px; margin-top: 14px; padding-top: 12px; border-top: 1px solid #E8F8F2; }

.rx-table { margin-top: 12px; }
</style>
