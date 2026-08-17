<template>
  <div class="traffic-dashboard" :style="themeVariables">
    <main class="dashboard-shell">
      <header class="page-toolbar">
        <div class="source-identity">
          <div class="source-icon">
            <component :is="theme.icon" />
          </div>
          <div>
            <div class="title-line">
              <h2>{{ title }}</h2>
            </div>
            <p>实时监测车位余量、占用情况与接口健康状态</p>
          </div>
        </div>

        <el-button class="refresh-button" :loading="refreshing" @click="fetchSource(true)">
          <el-icon><Refresh /></el-icon>
          刷新数据
        </el-button>
      </header>

      <section
        v-loading="loading"
        class="board-card"
        :class="`status-${source.status || 'pending'}`"
      >
        <div class="card-glow" />

        <div class="card-heading">
          <div>
            <span class="section-kicker">LIVE PARKING</span>
            <h3>{{ source.name || theme.shortName }}</h3>
            <p>更新时间 {{ formatTime(generatedAt) }}</p>
          </div>
          <div class="status-pill" :class="`status-${source.status || 'pending'}`">
            <el-icon v-if="source.status === 'healthy'"><CircleCheck /></el-icon>
            <el-icon v-else-if="loaded"><WarningFilled /></el-icon>
            <el-icon v-else><Connection /></el-icon>
            {{ statusLabel(source.status) }}
          </div>
        </div>

        <div class="overview-panel">
          <div class="occupancy-ring" :style="ringStyle">
            <div class="ring-inner">
              <strong>{{ occupancyRate }}<small>%</small></strong>
              <span>车位占用率</span>
            </div>
          </div>

          <div class="metric-grid">
            <div class="metric-item total">
              <span class="metric-label">总车位</span>
              <strong>{{ metrics.total }}</strong>
              <small>规划车位总量</small>
            </div>
            <div class="metric-item occupied">
              <span class="metric-label">已占用</span>
              <strong>{{ metrics.occupied }}</strong>
              <small>当前使用中</small>
            </div>
            <div class="metric-item free">
              <span class="metric-label">可用车位</span>
              <strong>{{ metrics.free }}</strong>
              <small>可立即停放</small>
            </div>
          </div>
        </div>

        <div v-if="loaded" class="health-banner" :class="`status-${source.status}`">
          <div class="health-icon">
            <el-icon v-if="source.status === 'healthy'"><CircleCheck /></el-icon>
            <el-icon v-else><WarningFilled /></el-icon>
          </div>
          <div>
            <strong>{{ source.status === 'healthy' ? '数据连接正常' : '数据源告警' }}</strong>
            <p>{{ source.message || '暂未返回状态说明' }}</p>
          </div>
        </div>

        <div class="detail-section">
          <div class="section-heading">
            <div>
              <h4>{{ source.key === 'parking204' ? '车型车位分布' : '车库使用明细' }}</h4>
              <p>各区域实时使用比例</p>
            </div>
            <span>{{ detailItems.length }} 项</span>
          </div>

          <div v-if="detailItems.length" class="detail-list">
            <div v-for="item in detailItems" :key="item.key" class="detail-item">
              <div class="detail-item-heading">
                <span>{{ item.label }}</span>
                <strong>{{ item.used }}<small> / {{ item.total }}</small></strong>
              </div>
              <div class="detail-track">
                <i :style="{ width: `${detailRate(item)}%` }" />
              </div>
              <div class="detail-meta">
                <span>占用 {{ detailRate(item) }}%</span>
                <span>剩余 {{ item.free }}</span>
              </div>
            </div>
          </div>

          <div v-else class="empty-detail">
            <div class="empty-icon"><el-icon><TrendCharts /></el-icon></div>
            <div>
              <strong>{{ loaded ? '暂无明细数据' : '正在获取车位数据' }}</strong>
              <p>{{ loaded ? '接口暂未返回分区或车型数据' : '请稍候，数据加载完成后将在这里显示' }}</p>
            </div>
          </div>
        </div>

        <footer class="freshness-footer">
          <div>
            <el-icon><Clock /></el-icon>
            <span>最近尝试</span>
            <strong>{{ formatTime(source.lastAttemptAt) }}</strong>
          </div>
          <i class="footer-divider" />
          <div>
            <el-icon><CircleCheck /></el-icon>
            <span>最近成功</span>
            <strong>{{ formatTime(source.lastSuccessAt) }}</strong>
          </div>
        </footer>
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { ElMessage, ElNotification } from 'element-plus'
import {
  CircleCheck,
  Clock,
  Connection,
  Guide,
  Location,
  OfficeBuilding,
  Refresh,
  TrendCharts,
  WarningFilled
} from '@element-plus/icons-vue'
import service from '@/utils/request.js'

const props = defineProps({
  sourceKey: {
    type: String,
    required: true
  },
  title: {
    type: String,
    required: true
  }
})

const dashboardThemes = {
  parking204: {
    shortName: '204国道服务区',
    icon: Guide,
    accent: '#2f6cf6',
    accentDark: '#1f4fc2',
    accentRgb: '47, 108, 246'
  },
  taicangSouth: {
    shortName: '太仓南站',
    icon: Location,
    accent: '#0e9f8a',
    accentDark: '#087466',
    accentRgb: '14, 159, 138'
  },
  taicang: {
    shortName: '太仓站',
    icon: OfficeBuilding,
    accent: '#7657db',
    accentDark: '#5537b5',
    accentRgb: '118, 87, 219'
  }
}

const emptySource = () => ({
  key: props.sourceKey,
  name: props.title,
  status: '',
  healthy: false,
  message: '',
  items: [],
  data: {}
})

const source = ref(emptySource())
const generatedAt = ref(null)
const loading = ref(false)
const refreshing = ref(false)
const loaded = ref(false)
const lastAlarmSignature = ref('')
let requestSequence = 0
let timer = null

const theme = computed(() => dashboardThemes[props.sourceKey] || dashboardThemes.parking204)
const themeVariables = computed(() => ({
  '--accent': theme.value.accent,
  '--accent-dark': theme.value.accentDark,
  '--accent-rgb': theme.value.accentRgb
}))

const metrics = computed(() => {
  if (source.value.key === 'parking204') {
    return {
      total: Number(source.value.total || 0),
      occupied: Number(source.value.occupied || 0),
      free: Number(source.value.free || 0)
    }
  }
  const data = source.value.data || {}
  return {
    total: Number(data.parkingTotal || 0),
    occupied: Number(data.parkingUsed || 0),
    free: Number(data.parkingFree || 0)
  }
})

const occupancyRate = computed(() => (
  metrics.value.total > 0
    ? Math.min(100, Math.round(metrics.value.occupied / metrics.value.total * 100))
    : 0
))

const ringStyle = computed(() => ({
  '--ring-angle': `${occupancyRate.value * 3.6}deg`
}))

const detailItems = computed(() => {
  if (source.value.key === 'parking204') {
    return (source.value.items || []).map(item => {
      const total = Number(item.space_count || 0)
      const used = Number(item.space_occupancy || 0)
      return {
        key: item.type_id,
        label: item.type_name || item.type_alias || `类型 ${item.type_id}`,
        total,
        used,
        free: Math.max(0, total - used)
      }
    })
  }

  const garages = source.value.data?.garages || {}
  return Object.entries(garages).map(([code, value]) => {
    const total = Number(value.total || 0)
    const used = Number(value.used || 0)
    return {
      key: code,
      label: value.name || `车库 ${code || '-'}`,
      total,
      used,
      free: Number(value.free ?? Math.max(0, total - used))
    }
  })
})

async function fetchSource(force = false) {
  if (force && refreshing.value && loaded.value) return

  const requestKey = props.sourceKey
  const requestId = ++requestSequence
  if (force) refreshing.value = true
  else if (!loaded.value) loading.value = true

  try {
    const response = await service.get(`/v1/traffic-dashboard/source/${requestKey}`, {
      params: { refresh: force },
      timeout: force ? 25000 : 10000,
      showLoading: false
    })
    if (requestId !== requestSequence || requestKey !== props.sourceKey) return

    source.value = { ...emptySource(), ...(response.data?.source || {}) }
    generatedAt.value = response.data?.generatedAt || null
    loaded.value = true
    notifyAlarm(source.value)
    if (force) ElMessage.success(`${source.value.name || props.title}数据拉取完成`)
  } catch {
    if (requestId === requestSequence && requestKey === props.sourceKey && force) {
      ElMessage.error(`${props.title}数据拉取失败，请查看数据源告警`)
    }
  } finally {
    if (requestId === requestSequence) {
      loading.value = false
      refreshing.value = false
    }
  }
}

function notifyAlarm(currentSource) {
  if (currentSource.status === 'healthy') {
    lastAlarmSignature.value = ''
    return
  }

  const signature = `${currentSource.key}:${currentSource.status}:${currentSource.message}`
  if (signature && signature !== lastAlarmSignature.value) {
    ElNotification({
      title: '交通看板告警',
      message: `${currentSource.name || props.title}：${currentSource.message || '数据异常'}`,
      type: 'error',
      duration: 5000
    })
  }
  lastAlarmSignature.value = signature
}

function detailRate(item) {
  return item.total > 0 ? Math.min(100, Math.round(item.used / item.total * 100)) : 0
}

function statusLabel(status) {
  const labels = {
    healthy: '运行正常',
    refreshing: '正在刷新',
    stale: '数据过期',
    not_configured: '等待配置',
    error: '接口异常'
  }
  return labels[status] || '连接中'
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').substring(0, 19) : '--'
}

watch(() => props.sourceKey, () => {
  requestSequence++
  source.value = emptySource()
  generatedAt.value = null
  loaded.value = false
  loading.value = false
  refreshing.value = false
  lastAlarmSignature.value = ''
  fetchSource(true)
})

onMounted(() => {
  fetchSource(true)
  timer = window.setInterval(() => fetchSource(false), 30000)
})

onUnmounted(() => {
  requestSequence++
  if (timer) window.clearInterval(timer)
})
</script>

<style scoped>
.traffic-dashboard {
  min-height: 100%;
  padding: 28px 24px 40px;
  box-sizing: border-box;
  background:
    radial-gradient(circle at 12% 5%, rgba(var(--accent-rgb), 0.1), transparent 28%),
    linear-gradient(145deg, #f8faff 0%, #f2f5fa 100%);
}

.dashboard-shell {
  width: 50%;
  margin: 0 auto;
}

.page-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 18px;
}

.source-identity { display: flex; align-items: center; gap: 14px; min-width: 0; }
.source-icon {
  display: grid;
  flex: 0 0 48px;
  width: 48px;
  height: 48px;
  place-items: center;
  border-radius: 15px;
  color: #fff;
  font-size: 23px;
  background: linear-gradient(145deg, var(--accent), var(--accent-dark));
  box-shadow: 0 10px 24px rgba(var(--accent-rgb), 0.3);
}
.title-line { display: flex; align-items: center; gap: 10px; }
.title-line h2 { margin: 0; color: #182033; font-size: 24px; letter-spacing: -0.3px; }
.source-identity p { margin: 6px 0 0; color: #8791a5; font-size: 14px; }
.refresh-button {
  flex: 0 0 auto;
  height: 40px;
  padding: 0 16px;
  border-color: rgba(var(--accent-rgb), 0.22);
  border-radius: 12px;
  color: var(--accent-dark);
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 5px 15px rgba(41, 55, 86, 0.06);
  font-size: 14px;
}
.refresh-button:hover { border-color: var(--accent); color: #fff; background: var(--accent); }

.board-card {
  position: relative;
  overflow: hidden;
  box-sizing: border-box;
  border: 1px solid rgba(225, 231, 242, 0.9);
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 18px 50px rgba(38, 52, 79, 0.1);
}
.card-glow { position: absolute; top: -90px; right: -85px; width: 230px; height: 230px; border-radius: 50%; background: rgba(var(--accent-rgb), 0.11); filter: blur(4px); pointer-events: none; }
.card-heading { position: relative; display: flex; justify-content: space-between; align-items: flex-start; gap: 18px; padding: 24px 26px 20px; }
.section-kicker { color: var(--accent); font-size: 12px; font-weight: 700; letter-spacing: 1.7px; }
.card-heading h3 { margin: 7px 0 5px; color: #172033; font-size: 28px; letter-spacing: -0.5px; }
.card-heading p { margin: 0; color: #9aa3b5; font-size: 13px; }
.status-pill { display: inline-flex; align-items: center; gap: 6px; padding: 7px 11px; border-radius: 999px; font-size: 13px; font-weight: 600; white-space: nowrap; }
.status-pill.status-healthy { color: #078461; background: #e8f8f2; }
.status-pill.status-refreshing, .status-pill.status-stale { color: #b66a0a; background: #fff4df; }
.status-pill.status-error, .status-pill.status-not_configured { color: #c44343; background: #fdecec; }
.status-pill.status-pending { color: #68738a; background: #eef1f6; }

.overview-panel { display: grid; grid-template-columns: 140px minmax(0, 1fr); gap: 24px; align-items: center; padding: 4px 26px 24px; }
.occupancy-ring {
  --ring-angle: 0deg;
  position: relative;
  display: grid;
  width: 132px;
  height: 132px;
  place-items: center;
  border-radius: 50%;
  background: conic-gradient(var(--accent) var(--ring-angle), #e9edf4 0deg);
  box-shadow: 0 12px 28px rgba(var(--accent-rgb), 0.13);
}
.occupancy-ring::before { position: absolute; inset: 11px; border-radius: inherit; background: #fff; content: ''; }
.ring-inner { position: relative; z-index: 1; text-align: center; }
.ring-inner strong { display: block; color: #182033; font-size: 36px; line-height: 1; letter-spacing: -1px; }
.ring-inner strong small { color: var(--accent); font-size: 16px; }
.ring-inner span { display: block; margin-top: 8px; color: #8c96a9; font-size: 12px; }
.metric-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); border: 1px solid #edf0f5; border-radius: 16px; background: #fafbfe; }
.metric-item { position: relative; min-width: 0; padding: 16px 13px; }
.metric-item + .metric-item::before { position: absolute; top: 16px; bottom: 16px; left: 0; width: 1px; background: #e7ebf2; content: ''; }
.metric-label { display: block; color: #8791a4; font-size: 13px; }
.metric-item strong { display: block; margin: 6px 0 5px; color: #243049; font-size: 30px; line-height: 1; }
.metric-item small { display: block; overflow: hidden; color: #a5adbb; font-size: 11px; text-overflow: ellipsis; white-space: nowrap; }
.metric-item.occupied strong { color: #e06262; }
.metric-item.free strong { color: #0d9b71; }

.health-banner { display: flex; align-items: center; gap: 11px; margin: 0 26px 24px; padding: 11px 13px; border-radius: 12px; }
.health-banner.status-healthy { color: #08765a; background: #eef9f5; }
.health-banner.status-refreshing, .health-banner.status-stale { color: #9c610f; background: #fff7e9; }
.health-banner.status-error, .health-banner.status-not_configured { color: #b83f3f; background: #fff0f0; }
.health-icon { display: grid; flex: 0 0 30px; width: 30px; height: 30px; place-items: center; border-radius: 9px; background: rgba(255, 255, 255, 0.72); font-size: 17px; }
.health-banner strong { display: block; font-size: 14px; }
.health-banner p { margin: 4px 0 0; opacity: 0.78; font-size: 12px; }

.detail-section { margin: 0 26px; padding: 20px 0 22px; border-top: 1px solid #edf0f5; }
.section-heading { display: flex; align-items: flex-start; justify-content: space-between; margin-bottom: 15px; }
.section-heading h4 { margin: 0; color: #2a3449; font-size: 16px; }
.section-heading p { margin: 5px 0 0; color: #a0a8b7; font-size: 12px; }
.section-heading > span { padding: 5px 9px; border-radius: 7px; color: var(--accent-dark); background: rgba(var(--accent-rgb), 0.08); font-size: 12px; }
.detail-list { display: grid; gap: 15px; }
.detail-item-heading, .detail-meta { display: flex; align-items: center; justify-content: space-between; }
.detail-item-heading span { color: #505b70; font-size: 13px; font-weight: 600; }
.detail-item-heading strong { color: #263147; font-size: 14px; }
.detail-item-heading strong small { color: #9fa7b5; font-weight: 400; }
.detail-track { height: 6px; margin: 7px 0 5px; overflow: hidden; border-radius: 999px; background: #edf0f5; }
.detail-track i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg, var(--accent), rgba(var(--accent-rgb), 0.65)); transition: width 0.45s ease; }
.detail-meta { color: #a0a8b7; font-size: 11px; }
.empty-detail { display: flex; align-items: center; gap: 12px; min-height: 70px; padding: 0 14px; border: 1px dashed #dfe4ed; border-radius: 13px; background: #fafbfc; }
.empty-icon { display: grid; width: 35px; height: 35px; place-items: center; border-radius: 11px; color: var(--accent); background: rgba(var(--accent-rgb), 0.09); font-size: 18px; }
.empty-detail strong { color: #697388; font-size: 13px; }
.empty-detail p { margin: 4px 0 0; color: #a2aaba; font-size: 11px; }

.freshness-footer { display: grid; grid-template-columns: 1fr 1px 1fr; align-items: center; gap: 18px; padding: 14px 26px; border-top: 1px solid #edf0f5; background: #fafbfc; }
.freshness-footer > div { display: grid; grid-template-columns: 16px auto 1fr; align-items: center; gap: 6px; min-width: 0; }
.freshness-footer .el-icon { color: var(--accent); font-size: 13px; }
.freshness-footer span { color: #9aa3b3; font-size: 11px; white-space: nowrap; }
.freshness-footer strong { overflow: hidden; color: #6c7689; font-size: 11px; font-weight: 500; text-align: right; text-overflow: ellipsis; white-space: nowrap; }
.footer-divider { width: 1px; height: 22px; background: #e3e7ee; }

@media (max-width: 1200px) {
  .dashboard-shell { width: 72%; }
}

@media (max-width: 760px) {
  .traffic-dashboard { padding: 20px 14px 30px; }
  .dashboard-shell { width: 100%; }
  .page-toolbar { align-items: flex-start; flex-direction: column; }
  .refresh-button { width: 100%; }
  .overview-panel { grid-template-columns: 1fr; justify-items: center; }
  .metric-grid { width: 100%; }
  .title-line { align-items: flex-start; flex-direction: column; gap: 5px; }
  .card-heading { padding: 20px; }
  .overview-panel { padding: 4px 20px 20px; }
  .health-banner { margin: 0 20px 20px; }
  .detail-section { margin: 0 20px; }
  .freshness-footer { grid-template-columns: 1fr; gap: 8px; padding: 14px 20px; }
  .footer-divider { display: none; }
  .freshness-footer strong { text-align: left; }
}
</style>
