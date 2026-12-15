<template>
  <div class="analytics">
    <div class="header">
      <h2>📊 运营数据总览</h2>
      <div class="header-right">
        <span class="last-update" v-if="lastUpdated">最后更新 {{ lastUpdated }}</span>
        <el-select v-model="intervalSec" size="small" style="width: 110px" @change="restartTimer">
          <el-option :value="15" label="每 15 秒刷新" />
          <el-option :value="30" label="每 30 秒刷新" />
          <el-option :value="60" label="每 60 秒刷新" />
        </el-select>
        <el-switch v-model="autoRefresh" active-text="实时刷新" @change="restartTimer" />
        <el-button text @click="fetchStats">刷新</el-button>
      </div>
    </div>

    <!-- 数据指标卡片 -->
    <div class="stats-row" v-loading="loading">
      <div class="stat-card" v-for="c in cards" :key="c.key" :class="{ clickable: c.path }"
        @click="c.path && router.push(c.path)">
        <p>{{ c.label }}</p>
        <h2 :class="{ flash: flashSet.has(c.key) }">{{ stats[c.key] }} <span>{{ c.unit }}</span></h2>
        <span class="go-hint" v-if="c.path">查看 →</span>
      </div>
    </div>

    <!-- 图表区 -->
    <div class="charts-row">
      <div class="chart-box">
        <h3>预约状态分布</h3>
        <div ref="pieChartRef" style="width: 100%; height: 350px;"></div>
      </div>
      <div class="chart-box">
        <h3>近 7 天预约趋势</h3>
        <div ref="lineChartRef" style="width: 100%; height: 350px;"></div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

const router = useRouter()

const pieChartRef = ref<HTMLElement | null>(null)
const lineChartRef = ref<HTMLElement | null>(null)
const loading = ref(false)
let pieChart: echarts.ECharts | null = null
let lineChart: echarts.ECharts | null = null

const stats = ref({
  petCount: 0,
  vetCount: 0,
  userCount: 0,
  appointmentCount: 0,
  recordCount: 0,
  followUpCount: 0,
  appointmentStatus: [] as { name: string; value: number }[],
  appointmentTrend: [] as { day: string; cnt: number }[]
})

const cards = [
  { key: 'petCount', label: '累计宠物', unit: '只', path: '/pets' },
  { key: 'vetCount', label: '在册医生', unit: '位', path: '/doctors' },
  { key: 'userCount', label: '注册用户', unit: '人', path: '/users' },
  { key: 'appointmentCount', label: '预约总量', unit: '次', path: '' },
  { key: 'recordCount', label: '电子病历', unit: '份', path: '/records' },
  { key: 'followUpCount', label: '随访计划', unit: '条', path: '/records?followUpOnly=1' }
] as const

// ---- 实时刷新 ----
const autoRefresh = ref(true)
const intervalSec = ref(30)
const lastUpdated = ref('')
const flashSet = ref(new Set<string>())
let timer: number | null = null

const restartTimer = () => {
  if (timer) { clearInterval(timer); timer = null }
  if (autoRefresh.value) {
    timer = window.setInterval(() => {
      // 页面不可见时跳过，回到可见立即拉一次
      if (document.hidden) return
      fetchStats(true)
    }, intervalSec.value * 1000)
  }
}

const STATUS_TEXT: Record<string, string> = {
  PENDING_PAY: '待支付',
  PAID: '已支付',
  CHECKED_IN: '已签到',
  IN_PROGRESS: '接诊中',
  DONE: '已完成',
  CANCELLED: '已取消'
}

const fetchStats = async (silent = false) => {
  if (!silent) loading.value = true
  try {
    const res: any = await http.get('/user/admin/stats')
    if (res.code === 0) {
      const d = res.data
      // 数字变化的卡片闪烁提示
      const changed = new Set<string>()
      for (const c of cards) {
        if (stats.value[c.key] !== (d[c.key] || 0)) changed.add(c.key)
      }
      stats.value.petCount = d.petCount || 0
      stats.value.vetCount = d.vetCount || 0
      stats.value.userCount = d.userCount || 0
      stats.value.appointmentCount = d.appointmentCount || 0
      stats.value.recordCount = d.recordCount || 0
      stats.value.followUpCount = d.followUpCount || 0
      if (changed.size > 0) {
        flashSet.value = changed
        window.setTimeout(() => { flashSet.value = new Set() }, 1200)
      }
      stats.value.appointmentStatus = (d.appointmentStatus || []).map((s: any) => ({
        name: STATUS_TEXT[s.name] || s.name,
        value: Number(s.value)
      }))
      stats.value.appointmentTrend = d.appointmentTrend || []
      lastUpdated.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
      await nextTick()
      renderCharts()
    } else if (!silent) {
      ElMessage.error(res.message || '数据加载失败')
    }
  } catch (e) {
    if (!silent) ElMessage.error('后端服务未启动或网络错误')
  } finally {
    if (!silent) loading.value = false
  }
}

const renderCharts = () => {
  // 饼图：预约状态分布
  if (pieChartRef.value) {
    if (!pieChart) pieChart = echarts.init(pieChartRef.value)
    pieChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0 },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        data: stats.value.appointmentStatus
      }]
    })
  }

  // 折线图：近 7 天预约趋势
  if (lineChartRef.value) {
    if (!lineChart) lineChart = echarts.init(lineChartRef.value)
    const days = stats.value.appointmentTrend.map((t) => String(t.day).substring(5))
    const values = stats.value.appointmentTrend.map((t) => Number(t.cnt))
    lineChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 20, top: 30, bottom: 30 },
      xAxis: { type: 'category', data: days, axisLabel: { show: false } },
      yAxis: { type: 'value', minInterval: 1, axisLabel: { show: false } },
      series: [{
        data: values,
        type: 'line',
        smooth: true,
        areaStyle: { opacity: 0.2 },
        itemStyle: { color: '#2E86C1' }
      }]
    })
  }
}

const handleResize = () => {
  pieChart?.resize()
  lineChart?.resize()
}

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  document.addEventListener('visibilitychange', handleVisibility)
  await fetchStats()
  restartTimer()
})

const handleVisibility = () => {
  if (!document.hidden && autoRefresh.value) fetchStats(true)
}

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  document.removeEventListener('visibilitychange', handleVisibility)
  if (timer) { clearInterval(timer); timer = null }
  pieChart?.dispose()
  lineChart?.dispose()
})
</script>

<style scoped>
.analytics { padding: 20px; }
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.header h2 { margin: 0; color: #303133; }
.header-right { display: flex; align-items: center; gap: 12px; }
.last-update { color: #909399; font-size: 12px; }
.stat-card h2.flash { animation: flash-num 1.2s ease; }
@keyframes flash-num {
  0% { color: #2E86C1; transform: scale(1.12); }
  100% { color: #303133; transform: scale(1); }
}
.stats-row { display: grid; grid-template-columns: repeat(6, 1fr); gap: 16px; margin-bottom: 20px; }
.stat-card { background: #fff; border: 1px solid #e4e7ed; padding: 20px; border-radius: 8px; position: relative; }
.stat-card.clickable { cursor: pointer; transition: box-shadow .2s, transform .2s; }
.stat-card.clickable:hover { box-shadow: 0 4px 14px rgba(46,134,193,.25); transform: translateY(-3px); border-color: #2E86C1; }
.go-hint { position: absolute; right: 12px; bottom: 10px; top: auto; font-size: 12px; color: #c0c4cc; opacity: 0; transition: opacity .2s; }
.stat-card.clickable:hover .go-hint { opacity: 1; color: #2E86C1; }
.stat-card p { color: #909399; font-size: 14px; margin-bottom: 10px; }
.stat-card h2 { color: #303133; font-size: 28px; margin: 0; }
.stat-card h2 span { font-size: 14px; color: #909399; font-weight: normal; }
.charts-row { display: flex; gap: 16px; }
.chart-box { flex: 1; background: #fff; border: 1px solid #e4e7ed; padding: 20px; border-radius: 8px; }
.chart-box h3 { color: #303133; margin: 0 0 15px; font-size: 15px; font-weight: normal; }
</style>
