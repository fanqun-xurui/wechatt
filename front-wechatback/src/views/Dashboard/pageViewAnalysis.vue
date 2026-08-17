<template>
  <div class="analysis-page">
    <div class="page-header">
      <div>
        <h2>{{ title }}数据分析</h2>
        <p>统计公众端页面访问量，支持按日期范围查看和导出。</p>
      </div>
      <div class="header-actions">
        <span class="time-label">数据时间</span>
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" @change="fetchTrend" />
        <el-radio-group v-model="period" class="period-switch">
          <el-radio-button value="day">按天查看</el-radio-button>
          <el-radio-button value="month">按月查看</el-radio-button>
        </el-radio-group>
        <el-button link type="primary" class="download-button" :loading="downloading" @click="downloadDetails"><el-icon><Download /></el-icon>下载数据明细</el-button>
      </div>
    </div>

    <section v-loading="loading" class="trend-card">
      <div class="trend-heading">
        <div>
          <h3>数据趋势</h3>
          <p>{{ period === 'day' ? '所选日期累计访问量' : '所选月份累计访问量' }}：<strong>{{ totalViews }}</strong> 次</p>
        </div>
      </div>
      <div ref="chartRef" class="trend-chart" />
    </section>
  </div>
</template>

<script setup>
import { nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import axios from 'axios'
import { Download } from '@element-plus/icons-vue'
import service from '@/utils/request.js'

const props = defineProps({
  pageKey: { type: String, required: true },
  title: { type: String, required: true }
})

const chartRef = ref(null)
const period = ref('day')
const dateRange = ref([])
const loading = ref(false)
const downloading = ref(false)
const totalViews = ref(0)
let chart = null

async function fetchTrend() {
  loading.value = true
  try {
    const response = await service.get(`/v1/analytics/page-views/${props.pageKey}`, {
      params: { period: period.value, startDate: dateRange.value?.[0], endDate: dateRange.value?.[1] },
      showLoading: false
    })
    const data = response.data || {}
    totalViews.value = Number(data.totalViews || 0)
    await nextTick()
    renderChart(data.points || [])
  } finally {
    loading.value = false
  }
}

function localDate(value) {
  const year = value.getFullYear()
  const month = String(value.getMonth() + 1).padStart(2, '0')
  const day = String(value.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function setDefaultRange() {
  const end = new Date()
  const start = new Date(end)
  if (period.value === 'month') start.setMonth(start.getMonth() - 11, 1)
  else start.setDate(start.getDate() - 29)
  dateRange.value = [localDate(start), localDate(end)]
}

async function downloadDetails() {
  downloading.value = true
  try {
    const apiBase = import.meta.env.VITE_API_URL || '/api'
    const token = localStorage.getItem('token')
    const response = await axios.get(`${apiBase}/v1/analytics/page-views/${props.pageKey}/export`, {
      params: { startDate: dateRange.value?.[0], endDate: dateRange.value?.[1] },
      responseType: 'blob',
      headers: token ? { Authorization: `Bearer ${token}` } : {}
    })
    const url = URL.createObjectURL(new Blob([response.data], { type: response.headers['content-type'] }))
    const link = document.createElement('a')
    link.href = url
    link.download = `${props.title}访问量明细.xlsx`
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 0)
  } finally {
    downloading.value = false
  }
}

function renderChart(points) {
  if (!chartRef.value) return
  if (!chart) chart = echarts.init(chartRef.value)
  const isDaily = period.value === 'day'
  // Keep every daily value in the line, while limiting visible markers for long date ranges.
  const markerStep = Math.max(1, Math.ceil(points.length / 31))
  const seriesData = points.map((point, index) => ({
    value: point.count,
    symbolSize: index % markerStep === 0 || index === points.length - 1 ? 10 : 0
  }))
  chart.setOption({
    color: ['#08b961'],
    tooltip: {
      trigger: 'axis',
      backgroundColor: '#fff',
      borderColor: '#dfe7e2',
      textStyle: { color: '#364152' },
      formatter: values => {
        const value = values[0]?.data
        const count = typeof value === 'object' ? value?.value : value
        return `${values[0]?.axisValue}<br/><b>访问量：${count ?? 0} 次</b>`
      }
    },
    grid: { left: 72, right: 42, top: 54, bottom: 76 },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: points.map(point => point.label),
      axisLine: { lineStyle: { color: '#edf0ee' } },
      axisTick: { show: false },
      axisLabel: {
        color: '#7a8492',
        margin: 18,
        interval: isDaily ? 4 : 0,
        formatter: value => isDaily ? value.slice(5) : value
      }
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#edf0ee' } },
      axisLabel: { color: '#7a8492' },
      axisLine: { show: false },
      axisTick: { show: false }
    },
    series: [{
      name: '访问量',
      type: 'line',
      smooth: false,
      symbol: 'circle',
      symbolSize: 10,
      showSymbol: true,
      lineStyle: { width: 3, color: '#08b961' },
      itemStyle: { color: '#08b961', borderColor: '#fff', borderWidth: 2 },
      data: seriesData,
      areaStyle: { color: 'rgba(8, 185, 97, 0.04)' }
    }],
    legend: {
      bottom: 16,
      icon: 'circle',
      itemWidth: 10,
      itemHeight: 10,
      textStyle: { color: '#4d5968', fontSize: 14 },
      data: ['访问量']
    }
  }, true)
}

function resizeChart() { chart?.resize() }
watch(period, () => { setDefaultRange(); fetchTrend() })
watch(() => props.pageKey, () => {
  setDefaultRange()
  fetchTrend()
})
onMounted(() => { setDefaultRange(); fetchTrend(); window.addEventListener('resize', resizeChart) })
onUnmounted(() => { window.removeEventListener('resize', resizeChart); chart?.dispose(); chart = null })
</script>

<style scoped>
.analysis-page { min-height: 100%; padding: 24px; box-sizing: border-box; background: #f6f8f7; }.page-header { display: flex; align-items: center; justify-content: space-between; gap: 18px; max-width: 1320px; margin: 0 auto 18px; }.page-header h2 { margin: 0 0 6px; color: #253041; font-size: 22px; }.page-header p { margin: 0; color: #84909d; font-size: 14px; }.header-actions { display: flex; align-items: center; gap: 10px; }.time-label { color: #606a78; font-size: 14px; white-space: nowrap; }.period-switch { flex: 0 0 auto; }.download-button { margin-left: 4px; font-size: 15px; }.trend-card { max-width: 1320px; min-height: 520px; margin: 0 auto; padding: 26px 30px 10px; box-sizing: border-box; border-radius: 8px; background: #fff; box-shadow: 0 2px 12px rgba(45, 66, 57, 0.04); }.trend-heading h3 { margin: 0; color: #263141; font-size: 20px; font-weight: 600; }.trend-heading p { margin: 14px 0 0; color: #76818e; font-size: 16px; }.trend-heading strong { color: #45505e; font-size: 20px; }.trend-chart { width: 100%; height: 410px; margin-top: 10px; } @media (max-width: 960px) { .page-header { align-items: flex-start; flex-direction: column; }.header-actions { flex-wrap: wrap; } } @media (max-width: 760px) { .analysis-page { padding: 16px; }.header-actions { align-items: stretch; flex-direction: column; width: 100%; }.trend-card { min-height: 430px; padding: 22px 14px 8px; }.trend-chart { height: 320px; } }
</style>
