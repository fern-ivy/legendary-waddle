<template>
  <div class="dashboard">
    <header class="header">
      <h1>📊 运营数据总览大屏</h1>
      <span>实时监控 · 全局视图</span>
    </header>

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
import { onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

const pieChartRef = ref<HTMLElement | null>(null)
const lineChartRef = ref<HTMLElement | null>(null)
const loading = ref(false)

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
    const pie = echarts.init(pieChartRef.value)
    pie.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0, textStyle: { color: '#889fbb' } },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        label: { color: '#fff' },
        data: stats.value.appointmentStatus
      }]
    })
  }

  // 折线图：近 7 天预约趋势
  if (lineChartRef.value) {
    const line = echarts.init(lineChartRef.value)
    const days = stats.value.appointmentTrend.map((t) => String(t.day).substring(5))
    const values = stats.value.appointmentTrend.map((t) => Number(t.cnt))
    line.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 40, right: 20, top: 30, bottom: 30 },
      xAxis: { type: 'category', data: days, axisLine: { lineStyle: { color: '#334' } }, axisLabel: { color: '#889fbb' } },
      yAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: 'rgba(255,255,255,0.05)' } }, axisLabel: { color: '#889fbb' } },
      series: [{
        data: values,
        type: 'line',
        smooth: true,
        areaStyle: { opacity: 0.2 },
        itemStyle: { color: '#00a2ff' }
      }]
    })
  }
}

onMounted(fetchStats)
</script>

<style scoped>
.dashboard { padding: 30px; }
.header { display: flex; justify-content: space-between; align-items: flex-end; margin-bottom: 30px; border-bottom: 1px solid rgba(255,255,255,0.1); padding-bottom: 15px; }
.header h1 { font-size: 26px; color: #00a2ff; margin: 0; }
.header span { color: #889fbb; font-size: 14px; }
.stats-row { display: grid; grid-template-columns: repeat(6, 1fr); gap: 16px; margin-bottom: 30px; }
.stat-card { background: rgba(255,255,255,0.03); border: 1px solid rgba(0, 162, 255, 0.2); padding: 20px; border-radius: 8px; }
.stat-card p { color: #889fbb; font-size: 14px; margin-bottom: 10px; }
.stat-card h2 { color: #fff; font-size: 30px; margin: 0; }
.stat-card h2 span { font-size: 14px; color: #889fbb; font-weight: normal; }
.charts-row { display: flex; gap: 20px; }
.chart-box { flex: 1; background: rgba(255,255,255,0.03); border: 1px solid rgba(255,255,255,0.1); padding: 20px; border-radius: 8px; }
.chart-box h3 { color: #fff; margin-bottom: 15px; font-size: 16px; font-weight: normal; }
</style>
