<template>
  <div class="dashboard">
    <!-- 统计卡片 -->
    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-icon icon-red"><el-icon><Money /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">¥{{ formatMoney2(data.todayBoxOffice) }}</div>
          <div class="stat-label">今日票房</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon icon-blue"><el-icon><Tickets /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">{{ data.todayOrders }}</div>
          <div class="stat-label">今日订单</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon icon-green"><el-icon><User /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">{{ data.totalUsers }}</div>
          <div class="stat-label">总用户数</div>
        </div>
      </div>
      <div class="stat-card">
        <div class="stat-icon icon-amber"><el-icon><Film /></el-icon></div>
        <div class="stat-info">
          <div class="stat-value">{{ data.showingMovies }} <span class="unit">部</span></div>
          <div class="stat-label">正在上映</div>
        </div>
      </div>
    </div>

    <!-- 图表 -->
    <div class="chart-row">
      <div class="panel">
        <div class="panel-title">近7日票房趋势</div>
        <div ref="trendRef" class="chart chart-lg"></div>
      </div>
      <div class="panel">
        <div class="panel-title">各影厅上座率</div>
        <div ref="occRef" class="chart chart-lg"></div>
      </div>
    </div>

    <div class="panel ranking-panel">
      <div class="panel-title">电影票房排行（近30天）</div>
      <div ref="rankRef" class="chart chart-rank"></div>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
// 按需引入 ECharts（看板只用到折线/饼/柱三类图），避免把完整图表库打进产物
import * as echarts from 'echarts/core'
import { BarChart, LineChart, PieChart } from 'echarts/charts'
import { GridComponent, LegendComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { Money, Tickets, User, Film } from '@element-plus/icons-vue'
import { getDashboardOverview } from '../../api/admin'
import { formatMoney2 } from '../../utils/format'

echarts.use([BarChart, LineChart, PieChart, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer])

const data = reactive({
  todayBoxOffice: 0,
  todayOrders: 0,
  totalUsers: 0,
  showingMovies: 0,
  boxOfficeTrend: [],
  hallOccupancy: [],
  movieRanking: []
})

const trendRef = ref(null)
const occRef = ref(null)
const rankRef = ref(null)
let charts = []
let resizeHandler = null

const COLORS = ['#66b3dd', '#f2bd6a', '#8ed8c5', '#f3a8a8', '#b8b0ea', '#9ed7f3']

function renderCharts() {
  disposeCharts()
  const narrow = typeof window !== 'undefined' && window.innerWidth < 720

  // 1. 近 7 日票房趋势
  if (trendRef.value) {
    const chart = echarts.init(trendRef.value)
    const dates = data.boxOfficeTrend.map((i) => i.date)
    const amounts = data.boxOfficeTrend.map((i) => Number(i.amount))
    chart.setOption({
      grid: { left: narrow ? 44 : 54, right: narrow ? 14 : 42, top: 26, bottom: 34 },
      tooltip: {
        trigger: 'axis',
        backgroundColor: 'rgba(255,255,255,0.96)',
        borderColor: '#d9eefb',
        borderWidth: 1,
        textStyle: { color: '#2b4457', fontSize: 12 },
        extraCssText: 'border-radius:12px;box-shadow:0 10px 26px rgba(83,146,186,.16);padding:9px 12px;',
        formatter: (params) => `${params[0].axisValue}<br/>票房：¥${Number(params[0].value).toFixed(2)}`
      },
      xAxis: {
        type: 'category',
        boundaryGap: true,
        data: dates,
        axisLine: { lineStyle: { color: '#dcecf6' } },
        axisTick: { show: false },
        axisLabel: { color: '#8da6b7', fontSize: narrow ? 9 : 10, margin: narrow ? 8 : 12, interval: narrow ? 1 : 0 }
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: '#eef7fc', type: 'dashed' } },
        axisLabel: { color: '#8da6b7', fontSize: 11, formatter: (v) => `¥${v}` }
      },
      series: [
        {
          type: 'line',
          data: amounts,
          smooth: 0.4,
          symbol: 'circle',
          symbolSize: 7,
          itemStyle: { color: '#66b3dd', borderColor: '#fff', borderWidth: 2 },
          lineStyle: { color: '#66b3dd', width: 2.5 },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(27, 127, 140, 0.28)' },
              { offset: 0.75, color: 'rgba(27, 127, 140, 0.06)' },
              { offset: 1, color: 'rgba(27, 127, 140, 0.01)' }
            ])
          },
          emphasis: { scale: 1.3 }
        }
      ]
    })
    charts.push(chart)
  }

  // 2. 各影厅上座率
  if (occRef.value) {
    const chart = echarts.init(occRef.value)
    const occ = data.hallOccupancy || []
    chart.setOption({
      color: COLORS,
      tooltip: {
        trigger: 'item',
        backgroundColor: 'rgba(255,255,255,0.96)',
        borderColor: '#d9eefb',
        borderWidth: 1,
        textStyle: { color: '#2b4457', fontSize: 12 },
        extraCssText: 'border-radius:12px;box-shadow:0 10px 26px rgba(83,146,186,.16);padding:9px 12px;',
        formatter: (p) => {
          const it = occ[p.dataIndex] || {}
          return `${p.name}<br/>上座率：${it.rate ?? 0}%（${it.sold ?? 0}/${it.total ?? 0} 座）`
        }
      },
      legend: {
        bottom: 2,
        icon: 'circle',
        itemWidth: 9,
        itemHeight: 9,
        itemGap: 18,
        textStyle: { color: '#6f889a', fontSize: 12 }
      },
      series: [
        {
          type: 'pie',
          radius: ['46%', '70%'],
          center: ['50%', '44%'],
          avoidLabelOverlap: true,
          itemStyle: { borderColor: '#fff', borderWidth: 2, borderRadius: 4 },
          label: { show: false },
          labelLine: { show: false },
          data: occ.map((o) => ({ name: o.name, value: Number(o.rate) }))
        }
      ]
    })
    charts.push(chart)
  }

  // 3. 电影票房排行（近 30 天）
  if (rankRef.value) {
    const chart = echarts.init(rankRef.value)
    const ranking = data.movieRanking || []
    chart.setOption({
      grid: { left: narrow ? 42 : 56, right: narrow ? 12 : 24, top: 22, bottom: narrow ? 54 : 40 },
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(102,179,221,0.07)' } },
        backgroundColor: 'rgba(255,255,255,0.96)',
        borderColor: '#d9eefb',
        borderWidth: 1,
        textStyle: { color: '#2b4457', fontSize: 12 },
        extraCssText: 'border-radius:12px;box-shadow:0 10px 26px rgba(83,146,186,.16);padding:9px 12px;',
        formatter: (params) => `${params[0].axisValue}<br/>票房：¥${Number(params[0].value).toFixed(2)}`
      },
      xAxis: {
        type: 'category',
        data: ranking.map((r) => r.title),
        axisLine: { lineStyle: { color: '#dcecf6' } },
        axisTick: { show: false },
        axisLabel: { color: '#7a93a5', fontSize: 12, margin: 12, interval: 0 }
      },
      yAxis: {
        type: 'value',
        splitLine: { lineStyle: { color: '#eef7fc', type: 'dashed' } },
        axisLabel: { color: '#8da6b7', fontSize: 11, formatter: (v) => `¥${v}` }
      },
      series: [
        {
          type: 'bar',
          data: ranking.map((r) => Number(r.amount)),
          barWidth: 30,
          itemStyle: {
            borderRadius: [6, 6, 0, 0],
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: '#ffd08f' },
              { offset: 1, color: '#66b3dd' }
            ])
          }
        }
      ]
    })
    charts.push(chart)
  }

  resizeHandler = () => charts.forEach((c) => c.resize())
  window.addEventListener('resize', resizeHandler)
}

function disposeCharts() {
  charts.forEach((c) => c.dispose())
  charts = []
  if (resizeHandler) {
    window.removeEventListener('resize', resizeHandler)
    resizeHandler = null
  }
}

async function load() {
  try {
    const res = await getDashboardOverview()
    Object.assign(data, res.data || {})
    if (!destroyed) renderCharts()
  } catch (e) {
    // ignore
  }
}

let destroyed = false
onMounted(load)
onBeforeUnmount(() => {
  destroyed = true
  disposeCharts()
})
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 18px;
}

.stat-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 22px 20px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(255, 255, 255, 0.96);
  box-shadow: 0 12px 32px rgba(96, 153, 190, 0.11);
  backdrop-filter: blur(12px);
  overflow: hidden;
  transition: transform 0.22s ease, box-shadow 0.22s ease;
}

.stat-card::after {
  content: '';
  position: absolute;
  right: -30px;
  top: -40px;
  width: 110px;
  height: 110px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(190, 229, 249, 0.45), transparent 70%);
  pointer-events: none;
}

.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 18px 40px rgba(96, 153, 190, 0.16);
}

.stat-icon {
  width: 54px;
  height: 54px;
  border-radius: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 23px;
  flex-shrink: 0;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.7);
}

.icon-red {
  background: linear-gradient(140deg, #eaf8ff, #c9ecfb);
  color: #438fbf;
}
.icon-blue {
  background: linear-gradient(140deg, #eef4ff, #d9e6ff);
  color: #6f8fd8;
}
.icon-green {
  background: linear-gradient(140deg, #effcf8, #d3f3ea);
  color: #3e9d86;
}
.icon-amber {
  background: linear-gradient(140deg, #fff8ec, #ffe6bd);
  color: #c1862d;
}

.stat-info {
  min-width: 0;
}

.stat-value {
  font-family: var(--font-serif);
  font-size: 29px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.15;
  letter-spacing: 0.3px;
}

.stat-value .unit {
  font-family: var(--font-sans);
  font-size: 13px;
  font-weight: 500;
  color: var(--text-3);
}

.stat-label {
  margin-top: 6px;
  font-size: 12.5px;
  color: var(--text-3);
  letter-spacing: 0.6px;
}

.chart-row {
  display: grid;
  grid-template-columns: minmax(0, 1.9fr) minmax(0, 1fr);
  gap: 18px;
  margin-top: 18px;
}

.panel {
  position: relative;
  padding: 20px 22px 14px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.84);
  border: 1px solid rgba(255, 255, 255, 0.96);
  box-shadow: 0 12px 34px rgba(96, 153, 190, 0.1);
  backdrop-filter: blur(10px);
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-serif);
  font-size: 17px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 1px;
}

.panel-title::before {
  content: '';
  width: 5px;
  height: 16px;
  border-radius: 999px;
  background: linear-gradient(180deg, #ffe0a6, #66b3dd);
}

.chart {
  width: 100%;
}

.chart-lg {
  height: 300px;
}

.chart-rank {
  height: 310px;
}

.ranking-panel {
  margin-top: 18px;
}

@media (max-width: 900px) {
  .stat-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .chart-row { grid-template-columns: 1fr; }
}

@media (max-width: 720px) {
  .stat-grid { gap: 10px; }
  .stat-card { flex-direction: column; align-items: flex-start; padding: 12px 11px; gap: 8px; border-radius: 18px; }
  .stat-icon { width: 34px; height: 34px; border-radius: 11px; font-size: 16px; }
  .stat-value { font-size: 18px; }
  .stat-label { font-size: 11px; margin-top: 2px; }
  .panel { padding: 14px 12px 10px; border-radius: 18px; }
  .panel-title { font-size: 15px; }
  .chart-lg { height: 230px; }
  .chart-rank { height: 270px; }
}
</style>
