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
        <el-button text @click="fetchAll">刷新</el-button>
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

    <!-- 图表区第一排：预约（原有） -->
    <div class="charts-row">
      <div class="chart-box">
        <h3>预约状态分布</h3>
        <div ref="pieChartRef" style="width: 100%; height: 320px;"></div>
      </div>
      <div class="chart-box">
        <h3>近 7 天预约趋势</h3>
        <div ref="lineChartRef" style="width: 100%; height: 320px;"></div>
      </div>
    </div>

    <!-- 周期切换 -->
    <div class="section-bar">
      <h3>周期分析</h3>
      <el-radio-group v-model="period" size="small" @change="fetchAnalytics">
        <el-radio-button label="day">今日</el-radio-button>
        <el-radio-button label="week">近一周</el-radio-button>
        <el-radio-button label="month">近一月</el-radio-button>
      </el-radio-group>
    </div>

    <!-- 各类数据速览 -->
    <div class="mini-stats">
      <span v-for="m in miniStats" :key="m.label" class="mini-chip" :style="{ borderColor: m.color }">
        <i class="dot" :style="{ background: m.color }"></i>{{ m.label }} <b>{{ m.value }}</b>
      </span>
    </div>

    <!-- 第二排：宠物规模 + 病历类型 -->
    <div class="charts-row">
      <div class="chart-box">
        <h3>宠物种类分布</h3>
        <div ref="petChartRef" style="width: 100%; height: 320px;"></div>
      </div>
      <div class="chart-box">
        <h3>病历类型分布（按接诊科室）</h3>
        <div ref="recordChartRef" style="width: 100%; height: 320px;"></div>
      </div>
    </div>

    <!-- 第三排：医生接诊量与接诊率 -->
    <div class="charts-row">
      <div class="chart-box">
        <h3>各医生接诊数量与接诊率</h3>
        <div ref="vetChartRef" style="width: 100%; height: 340px;"></div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, computed, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { http } from '@petclinic/shared'

const router = useRouter()

const pieChartRef = ref<HTMLElement | null>(null)
const lineChartRef = ref<HTMLElement | null>(null)
const petChartRef = ref<HTMLElement | null>(null)
const recordChartRef = ref<HTMLElement | null>(null)
const vetChartRef = ref<HTMLElement | null>(null)
const loading = ref(false)

let pieChart: echarts.ECharts | null = null
let lineChart: echarts.ECharts | null = null
let petChart: echarts.ECharts | null = null
let recordChart: echarts.ECharts | null = null
let vetChart: echarts.ECharts | null = null

// 统一配色，保证四张图风格一致
const C = {
  blue: '#2E86C1',
  green: '#67c23a',
  orange: '#e6a23c',
  red: '#f56c6c',
  gray: '#909399',
  purple: '#9254de',
  teal: '#13c2c2'
}
const PALETTE = [C.blue, C.green, C.orange, C.red, C.purple, C.teal, '#fa8c16', '#2f54eb']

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

// 周期分析数据
const period = ref<'day' | 'week' | 'month'>('week')
const analytics = ref({
  petTotal: 0,
  userTotal: 0,
  apptTotal: 0,
  petToday: 0,
  petWeek: 0,
  petMonth: 0,
  petSpeciesDist: [] as { name: string; value: number }[],
  recordTypeDist: [] as { name: string; value: number }[],
  vetConsult: [] as { name: string; total: number; done: number; rate: number }[]
})

// 周期分析上方的各类数据速览
const miniStats = computed(() => {
  const a = analytics.value
  const find = (n: string) => a.petSpeciesDist.find((s) => s.name === n)?.value ?? 0
  const other = a.petSpeciesDist
    .filter((s) => s.name !== '小狗' && s.name !== '小猫')
    .reduce((t, s) => t + s.value, 0)
  return [
    { label: '小狗', value: find('小狗'), color: '#409eff' },
    { label: '小猫', value: find('小猫'), color: '#67c23a' },
    { label: '其他宠物', value: other, color: '#9254de' },
    { label: '注册用户', value: a.userTotal, color: '#e6a23c' },
    { label: '预约总量', value: a.apptTotal, color: '#f56c6c' }
  ]
})

// 物种显示名：数据库存的是 犬/猫/兔/其他 等，图表上用更友好的叫法
const speciesText = (s: string) => {
  if (s === '犬') return '小狗'
  if (s === '猫') return '小猫'
  if (s === '兔') return '小兔'
  return s || '其他'
}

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
      fetchAnalytics(true)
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

const fetchAnalytics = async (silent = false) => {
  try {
    const res: any = await http.get('/user/admin/analytics', { params: { range: period.value } })
    if (res.code === 0) {
      const d = res.data
      analytics.value = {
        petTotal: d.petTotal || 0,
        userTotal: d.userTotal || 0,
        apptTotal: d.apptTotal || 0,
        petToday: d.petToday || 0,
        petWeek: d.petWeek || 0,
        petMonth: d.petMonth || 0,
        petSpeciesDist: (d.petSpeciesDist || []).map((s: any) => ({
          name: speciesText(s.name), value: Number(s.value)
        })),
        recordTypeDist: (d.recordTypeDist || []).map((s: any) => ({ name: s.name, value: Number(s.value) })),
        vetConsult: (d.vetConsult || []).map((v: any) => ({
          name: v.name, total: Number(v.total), done: Number(v.done), rate: Number(v.rate)
        }))
      }
      await nextTick()
      renderAnalyticsCharts()
    } else if (!silent) {
      ElMessage.error(res.message || '周期分析数据加载失败')
    }
  } catch (e) {
    if (!silent) ElMessage.error('周期分析数据加载失败')
  }
}

const fetchAll = async () => {
  await Promise.all([fetchStats(), fetchAnalytics()])
}

const baseTooltip = { trigger: 'item' }

const renderCharts = () => {
  // 饼图：预约状态分布
  if (pieChartRef.value) {
    if (!pieChart) pieChart = echarts.init(pieChartRef.value)
    pieChart.setOption({
      color: PALETTE,
      tooltip: baseTooltip,
      legend: { bottom: 0 },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['50%', '45%'],
        padAngle: 3,
        itemStyle: { borderRadius: 6 },
        label: { position: 'inside', formatter: '{b}\n{c}', color: '#fff', fontSize: 12, lineHeight: 16 },
        labelLine: { show: false },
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
        itemStyle: { color: C.blue }
      }]
    })
  }
}

const renderAnalyticsCharts = () => {
  // 有间隙的环形图：宠物种类分布（小狗 / 小猫 / 小兔 等），中心显示宠物总数
  if (petChartRef.value) {
    if (!petChart) petChart = echarts.init(petChartRef.value)
    const list = [...analytics.value.petSpeciesDist].sort((x, y) => y.value - x.value)
    const total = analytics.value.petTotal
    petChart.setOption({
      color: PALETTE,
      tooltip: { trigger: 'item', formatter: (p: any) => `${p.name}：${p.value} 只（${p.percent}%）` },
      legend: { bottom: 0, icon: 'circle', itemWidth: 9, itemHeight: 9 },
      graphic: [{
        type: 'text', left: 'center', top: '38%',
        style: { text: String(total), fontSize: 30, fontWeight: 'bold', fill: '#303133', textAlign: 'center' }
      }, {
        type: 'text', left: 'center', top: '51%',
        style: { text: '宠物总数（只）', fontSize: 12, fill: '#909399', textAlign: 'center' }
      }],
      series: [{
        type: 'pie',
        radius: ['42%', '68%'],
        center: ['50%', '44%'],
        padAngle: 3,
        itemStyle: { borderRadius: 6 },
        label: {
          position: 'inside', color: '#fff', fontSize: 12, lineHeight: 16,
          formatter: (p: any) => (p.percent >= 10 ? `${p.name}\n${p.value}` : '')
        },
        labelLine: { show: false },
        data: list
      }]
    })
  }

  // 横向渐变排行条：病历类型（科室）分布，从多到少排列
  if (recordChartRef.value) {
    if (!recordChart) recordChart = echarts.init(recordChartRef.value)
    const list = [...analytics.value.recordTypeDist].sort((x, y) => y.value - x.value)
    const colors = [C.blue, C.green, C.orange, C.red, C.purple, C.teal]
    recordChart.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: (ps: any) => `${ps[0].name}：${ps[0].value} 份` },
      grid: { left: 70, right: 55, top: 20, bottom: 30 },
      xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#f0f2f5' } } },
      yAxis: {
        type: 'category',
        data: list.map((d) => d.name),
        inverse: true,
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: '#606266', fontSize: 13 }
      },
      series: [{
        type: 'bar',
        data: list.map((d, i) => ({
          value: d.value,
          itemStyle: {
            borderRadius: 9,
            color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
              { offset: 0, color: colors[i % colors.length] + 'cc' },
              { offset: 1, color: colors[i % colors.length] }
            ])
          }
        })),
        barWidth: 18,
        showBackground: true,
        backgroundStyle: { color: '#f5f7fa', borderRadius: 9 },
        label: { show: true, position: 'right', color: '#606266', fontWeight: 'bold', formatter: '{c} 份' }
      }]
    })
  }

  // 柱线组合：各医生接诊数量（柱）+ 接诊率（折线，右轴 %）
  if (vetChartRef.value) {
    if (!vetChart) vetChart = echarts.init(vetChartRef.value)
    const list = analytics.value.vetConsult
    vetChart.setOption({
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        formatter: (params: any) => {
          const rows = (params as any[]).map((p) => `${p.marker}${p.seriesName}：${p.seriesType === 'line' ? p.value + '%' : p.value + ' 次'}`)
          return `${params[0].name}<br/>` + rows.join('<br/>')
        }
      },
      legend: { bottom: 0 },
      grid: { left: 50, right: 50, top: 40, bottom: 50 },
      xAxis: { type: 'category', data: list.map((v) => v.name), axisLabel: { interval: 0, rotate: 0 } },
      yAxis: [
        { type: 'value', name: '接诊量', minInterval: 1 },
        { type: 'value', name: '接诊率', max: 100, axisLabel: { formatter: '{value}%' } }
      ],
      series: [
        {
          name: '预约总量',
          type: 'bar',
          data: list.map((v) => v.total),
          barWidth: 22,
          itemStyle: {
            borderRadius: [5, 5, 0, 0],
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: '#5aabff' },
              { offset: 1, color: C.blue }
            ])
          }
        },
        {
          name: '完成接诊',
          type: 'bar',
          data: list.map((v) => v.done),
          barWidth: 22,
          itemStyle: {
            borderRadius: [5, 5, 0, 0],
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: '#8fdfb4' },
              { offset: 1, color: C.green }
            ])
          }
        },
        {
          name: '接诊率',
          type: 'line',
          yAxisIndex: 1,
          data: list.map((v) => v.rate),
          smooth: true,
          symbol: 'circle',
          symbolSize: 8,
          lineStyle: { width: 3, color: C.orange },
          itemStyle: { color: C.orange },
          label: { show: true, position: 'top', formatter: '{c}%', color: C.orange, fontSize: 11 }
        }
      ]
    })
  }
}

const handleResize = () => {
  pieChart?.resize()
  lineChart?.resize()
  petChart?.resize()
  recordChart?.resize()
  vetChart?.resize()
}

onMounted(async () => {
  window.addEventListener('resize', handleResize)
  document.addEventListener('visibilitychange', handleVisibility)
  await fetchAll()
  restartTimer()
})

const handleVisibility = () => {
  if (!document.hidden && autoRefresh.value) fetchAll()
}

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  document.removeEventListener('visibilitychange', handleVisibility)
  if (timer) { clearInterval(timer); timer = null }
  pieChart?.dispose()
  lineChart?.dispose()
  petChart?.dispose()
  recordChart?.dispose()
  vetChart?.dispose()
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
.charts-row { display: flex; gap: 16px; margin-bottom: 16px; }
.chart-box { flex: 1; background: #fff; border: 1px solid #e4e7ed; padding: 20px; border-radius: 8px; }
.chart-box h3 { color: #303133; margin: 0 0 15px; font-size: 15px; font-weight: normal; }
.section-bar { display: flex; justify-content: space-between; align-items: center; margin: 4px 0 14px; }
.mini-stats { display: flex; gap: 10px; flex-wrap: wrap; margin: -6px 0 14px; }
.mini-chip { display: inline-flex; align-items: center; gap: 6px; padding: 6px 14px; border: 1px solid; border-radius: 999px; background: #fff; font-size: 13px; color: #606266; }
.mini-chip b { color: #303133; font-size: 15px; }
.mini-chip .dot { width: 8px; height: 8px; border-radius: 50%; display: inline-block; }
.section-bar h3 { color: #303133; margin: 0; font-size: 15px; font-weight: normal; }
</style>
