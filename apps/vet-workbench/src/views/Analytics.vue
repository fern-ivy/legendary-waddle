<template>
  <div class="analytics">
    <div class="header">
      <h2>📊 运营数据总览</h2>
      <el-button text @click="fetchStats">刷新</el-button>
    </div>

    <!-- 数据指标卡片 -->
    <div class="stats-row" v-loading="loading">
      <div class="stat-card">
        <p>累计宠物</p>
        <h2>{{ stats.petCount }} <span>只</span></h2>
      </div>
      <div class="stat-card">
        <p>在册医生</p>
        <h2>{{ stats.vetCount }} <span>位</span></h2>
      </div>
      <div class="stat-card">
        <p>注册用户</p>
        <h2>{{ stats.userCount }} <span>人</span></h2>
      </div>
      <div class="stat-card">
        <p>预约总量</p>
        <h2>{{ stats.appointmentCount }} <span>次</span></h2>
      </div>
      <div class="stat-card">
        <p>电子病历</p>
        <h2>{{ stats.recordCount }} <span>份</span></h2>
      </div>
      <div class="stat-card">
        <p>随访计划</p>
        <h2>{{ stats.followUpCount }} <span>条</span></h2>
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
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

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

const STATUS_TEXT: Record<string, string> = {
  PENDING_PAY: '待支付',
  PAID: '已支付',
  CHECKED_IN: '已签到',
  IN_PROGRESS: '接诊中',
  DONE: '已完成',
  CANCELLED: '已取消'
}

const fetchStats = async () => {
  loading.value = true
  try {
    const res: any = await http.get('/user/admin/stats')
    if (res.code === 0) {
      const d = res.data
      stats.value.petCount = d.petCount || 0
      stats.value.vetCount = d.vetCount || 0
      stats.value.userCount = d.userCount || 0
      stats.value.appointmentCount = d.appointmentCount || 0
      stats.value.recordCount = d.recordCount || 0
      stats.value.followUpCount = d.followUpCount || 0
      stats.value.appointmentStatus = (d.appointmentStatus || []).map((s: any) => ({
        name: STATUS_TEXT[s.name] || s.name,
        value: Number(s.value)
      }))
      stats.value.appointmentTrend = d.appointmentTrend || []
      await nextTick()
      renderCharts()
    } else {
      ElMessage.error(res.message || '数据加载失败')
    }
  } catch (e) {
    ElMessage.error('后端服务未启动或网络错误')
  } finally {
    loading.value = false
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
      xAxis: { type: 'category', data: days },
      yAxis: { type: 'value', minInterval: 1 },
      series: [{
        data: values,
        type: 'line',
        smooth: true,
        areaStyle: { opacity: 0.2 },
        itemStyle: { color: '#409eff' }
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
  await fetchStats()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  pieChart?.dispose()
  lineChart?.dispose()
})
</script>

<style scoped>
.analytics { padding: 20px; }
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.header h2 { margin: 0; color: #303133; }
.stats-row { display: grid; grid-template-columns: repeat(6, 1fr); gap: 16px; margin-bottom: 20px; }
.stat-card { background: #fff; border: 1px solid #e4e7ed; padding: 20px; border-radius: 8px; }
.stat-card p { color: #909399; font-size: 14px; margin-bottom: 10px; }
.stat-card h2 { color: #303133; font-size: 28px; margin: 0; }
.stat-card h2 span { font-size: 14px; color: #909399; font-weight: normal; }
.charts-row { display: flex; gap: 16px; }
.chart-box { flex: 1; background: #fff; border: 1px solid #e4e7ed; padding: 20px; border-radius: 8px; }
.chart-box h3 { color: #303133; margin: 0 0 15px; font-size: 15px; font-weight: normal; }
</style>
