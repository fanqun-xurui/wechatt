<template>
  <div class="convenience-page">
    <header class="page-header">
      <div class="red-line" />
      <div class="header-main">
        <h1>204国道服务区</h1>
        <p>实时停车信息查询<span>{{ lastUpdate ? ` · 更新于 ${lastUpdate}` : ' · 正在获取数据' }}</span></p>
      </div>
    </header>

    <main class="content">
      <div v-if="loadError" class="error-notice" role="alert">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M12 9v4m0 4h.01M10.3 3.7L2.5 17.2A2 2 0 004.2 20h15.6a2 2 0 001.7-2.8L13.7 3.7a2 2 0 00-3.4 0z" />
        </svg>
        <div>
          <strong>实时车位获取失败</strong>
          <p>请稍后刷新，现场车位请以服务区指引为准。</p>
        </div>
      </div>

      <section class="availability-card">
        <div class="availability-heading">
          <span>当前空闲车位</span>
          <button
            class="refresh-button"
            type="button"
            :disabled="refreshing"
            :aria-label="refreshing ? '车位数据刷新中' : '刷新车位数据'"
            @click="refresh"
          >
            <svg :class="{ spinning: refreshing }" viewBox="0 0 24 24" aria-hidden="true">
              <path d="M20 11a8 8 0 10-2.34 5.66M20 4v7h-7" />
            </svg>
            {{ refreshing ? '刷新中' : '刷新' }}
          </button>
        </div>
        <div class="available-number">
          <strong>{{ hasData ? totalAvailable : '--' }}</strong><span>个</span>
        </div>
        <p class="availability-tip">{{ occupancyTip }}</p>

        <div class="quick-stats">
          <div>
            <span>车位总数</span>
            <strong>{{ hasData ? totalSpaces : '--' }}</strong>
          </div>
          <i />
          <div>
            <span>已使用</span>
            <strong>{{ hasData ? totalOccupied : '--' }}</strong>
          </div>
        </div>
      </section>

      <section class="service-card parking-details">
        <div class="card-title">
          <div class="title-icon">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M5 17h14l-1-7-2-3H8l-2 3-1 7zm2-4h10M7 17v2m10-2v2" />
            </svg>
          </div>
          <div>
            <h2>各类车位</h2>
            <p>查看不同车辆的车位使用情况</p>
          </div>
        </div>

        <div v-if="parkingData.length" class="parking-list">
          <div v-for="item in parkingData" :key="item.type_id" class="parking-item">
            <div class="parking-item-heading">
              <div class="parking-type-summary">
                <strong class="parking-type-name">{{ item.type_name || item.type_alias || `车位类型 ${item.type_id}` }}</strong>
                <span>已使用 {{ Number(item.space_occupancy || 0) }}/{{ Number(item.space_count || 0) }}</span>
              </div>
              <div class="parking-availability">
                <span>空闲</span>
                <strong>{{ availableSpaces(item) }}</strong>
              </div>
            </div>
            <div class="parking-progress">
              <i :style="{ width: `${occupancyPercent(item)}%` }" />
            </div>
          </div>
        </div>

        <div v-else class="empty-state">
          <span class="loading-mark" :class="{ active: loading }" />
          <strong>{{ loading ? '正在加载车位信息' : '暂无车位信息' }}</strong>
          <p>请稍后刷新查看</p>
        </div>
      </section>

      <section class="service-card charging-card">
        <div class="card-title">
          <div class="title-icon charge-icon">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M13 2L4 14h8l-1 8 9-12h-8l1-8z" /></svg>
          </div>
          <div>
            <h2>充电车位</h2>
            <p>新能源车辆充电泊位信息</p>
          </div>
        </div>

        <div class="charging-layout">
          <div class="charge-total-card">
            <strong>{{ hasData ? chargeTotal : '--' }}</strong>
            <span>充电车位总数</span>
          </div>
          <div class="charge-detail-list">
            <div class="charge-detail-item">
              <div class="charge-vehicle">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <rect x="2" y="5" width="13" height="10" />
                  <path d="M15 9h3l3 3v3h-3m-13 0h10M6 18a2 2 0 100-4 2 2 0 000 4zm11 0a2 2 0 100-4 2 2 0 000 4z" />
                </svg>
                <div><span>大型车辆</span><strong>{{ truckPiles }}</strong></div>
              </div>
              <div class="charge-use"><span>空闲数</span><strong>{{ truckAvailable }}</strong></div>
            </div>
            <div class="charge-detail-item">
              <div class="charge-vehicle">
                <svg viewBox="0 0 24 24" aria-hidden="true">
                  <path d="M5 11l2-4h10l2 4M3 11h18v6H3v-6zm3 6v2m12-2v2M6 14h2m8 0h2" />
                </svg>
                <div><span>小型车辆</span><strong>{{ busPiles }}</strong></div>
              </div>
              <div class="charge-use"><span>空闲数</span><strong>{{ busAvailable }}</strong></div>
            </div>
          </div>
        </div>
      </section>

      <aside class="friendly-notice">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="12" cy="12" r="9" />
          <path d="M12 10v6m0-9h.01" />
        </svg>
        <p><strong>温馨提示：</strong>车辆进出可能造成数据短暂变化，请以服务区现场指引为准。</p>
      </aside>
    </main>

    <footer class="page-footer">太仓市交通服务 · 便民出行</footer>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'

defineOptions({ name: 'Parking204' })

const parkingData = ref([])
const lastUpdate = ref('')
const loading = ref(false)
const refreshing = ref(false)
const loadError = ref('')
let timer = null

const hasData = computed(() => parkingData.value.length > 0)
const totalSpaces = computed(() => parkingData.value.reduce((sum, item) => sum + Number(item.space_count || 0), 0))
const totalOccupied = computed(() => parkingData.value.reduce((sum, item) => sum + Number(item.space_occupancy || 0), 0))
const totalAvailable = computed(() => Math.max(0, totalSpaces.value - totalOccupied.value))
const totalOccupancyRate = computed(() => (
  totalSpaces.value > 0
    ? Math.min(100, Math.round(totalOccupied.value / totalSpaces.value * 100))
    : 0
))
const availabilityState = computed(() => {
  if (!parkingData.value.length) return 'loading'
  if (totalAvailable.value === 0 || totalOccupancyRate.value >= 90) return 'busy'
  if (totalOccupancyRate.value >= 70) return 'crowded'
  return 'available'
})
const occupancyTip = computed(() => {
  if (!parkingData.value.length) return '正在为您查询服务区实时车位'
  if (availabilityState.value === 'busy') return '建议留意现场引导或提前安排停车'
  if (availabilityState.value === 'crowded') return '目前仍有空闲车位，请尽快前往'
  return '目前空闲车位较充足，可正常前往'
})

const smallCharge = computed(() => parkingData.value.find(item => Number(item.type_id) === 2) || {})
const largeCharge = computed(() => parkingData.value.find(item => Number(item.type_id) === 4) || {})
const chargeTotal = computed(() => Number(smallCharge.value.space_count || 0) + Number(largeCharge.value.space_count || 0))
const truckPiles = computed(() => Number(largeCharge.value.space_count || 0))
const truckAvailable = computed(() => availableSpaces(largeCharge.value))
const busPiles = computed(() => Number(smallCharge.value.space_count || 0))
const busAvailable = computed(() => availableSpaces(smallCharge.value))

function availableSpaces(item) {
  const total = Number(item.space_count || 0)
  const used = Number(item.space_occupancy || 0)
  return Math.max(0, total - used)
}

function occupancyPercent(item) {
  const total = Number(item.space_count || 0)
  const used = Number(item.space_occupancy || 0)
  return total > 0 ? Math.min(100, Math.round(used / total * 100)) : 0
}

function formatTime() {
  const now = new Date()
  return [now.getHours(), now.getMinutes(), now.getSeconds()]
    .map(value => String(value).padStart(2, '0'))
    .join(':')
}

async function fetchData() {
  if (!parkingData.value.length) loading.value = true

  try {
    const response = await fetch(`/api/v1/public/parking_space/occupancynum?_=${Date.now()}`)
    if (!response.ok) throw new Error(`HTTP ${response.status}`)
    const data = await response.json()
    if (!Array.isArray(data)) throw new Error('数据格式不正确')
    parkingData.value = data
    lastUpdate.value = formatTime()
    loadError.value = ''
    return true
  } catch (error) {
    loadError.value = error instanceof Error ? error.message : '数据连接异常'
    return false
  } finally {
    loading.value = false
  }
}

async function refresh() {
  if (refreshing.value) return
  refreshing.value = true
  const startedAt = Date.now()
  try {
    const success = await fetchData()
    const remaining = 500 - (Date.now() - startedAt)
    if (remaining > 0) await new Promise(resolve => setTimeout(resolve, remaining))
    if (success) ElMessage.success('车位数据已刷新')
    else ElMessage.error('刷新失败，请稍后重试')
  } finally {
    refreshing.value = false
  }
}

onMounted(() => {
  fetchData()
  timer = window.setInterval(fetchData, 30000)
})

onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<style scoped>
.convenience-page {
  --blue: #1b5b96;
  --blue-dark: #103e6c;
  --blue-soft: #eaf3fb;
  --green: #16805f;
  max-width: 520px;
  min-height: 100vh;
  margin: 0 auto;
  color: #283a4d;
  background: #f2f5f8;
  font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

.page-header {
  position: relative;
  padding: calc(15px + env(safe-area-inset-top)) 20px 16px;
  color: #fff;
  background: linear-gradient(145deg, #103e6c 0%, #1d619e 100%);
}
.red-line { position: absolute; top: 0; right: 0; left: 0; height: 3px; background: #c73538; }
.header-main { padding: 2px 0; text-align: center; }
.header-main h1 { margin: 0; font-size: 23px; letter-spacing: 1px; }
.header-main p { margin: 5px 0 0; color: #d9e8f5; font-size: 12px; }
.header-main p span { color: #bcd3e7; font-size: 10px; }

.content { padding: 14px 14px 22px; }
.availability-card, .service-card { margin-bottom: 14px; border: 1px solid #dfe5eb; border-radius: 12px; background: #fff; box-shadow: 0 4px 13px rgba(35, 61, 88, 0.06); }
.availability-card { overflow: hidden; padding: 18px 17px 0; }
.availability-heading { display: flex; align-items: center; justify-content: space-between; }
.availability-heading > span { color: #526579; font-size: 14px; font-weight: 600; }
.refresh-button { display: inline-flex; align-items: center; gap: 3px; padding: 4px 7px; border: 1px solid #cbd9e6; border-radius: 6px; color: var(--blue); background: #f5f9fc; font: inherit; font-size: 11px; }
.refresh-button svg { width: 14px; height: 14px; fill: none; stroke: currentColor; stroke-linecap: round; stroke-linejoin: round; stroke-width: 1.9; }
.refresh-button:disabled { opacity: 0.58; }
.refresh-button svg.spinning { animation: spin 0.8s linear infinite; }
.available-number { margin-top: 8px; color: var(--green); }
.available-number strong { font-family: Arial, sans-serif; font-size: 54px; line-height: 1; letter-spacing: -2px; }
.available-number span { margin-left: 5px; color: #68798a; font-size: 14px; }
.availability-tip { margin: 7px 0 16px; color: #82909f; font-size: 12px; }
.quick-stats { display: grid; grid-template-columns: 1fr 1px 1fr; align-items: center; margin: 0 -17px; padding: 12px 17px; border-top: 1px solid #e8ecf0; background: #f8fafc; }
.quick-stats div { text-align: center; }
.quick-stats > i { width: 1px; height: 28px; background: #e0e5ea; }
.quick-stats span { display: block; color: #8491a0; font-size: 10px; }
.quick-stats strong { display: block; margin-top: 4px; color: #334a62; font-family: Arial, sans-serif; font-size: 18px; }

.service-card { overflow: hidden; }
.card-title { display: flex; align-items: center; gap: 10px; padding: 15px 16px; border-bottom: 1px solid #e7ebef; }
.title-icon { display: grid; flex: 0 0 34px; width: 34px; height: 34px; place-items: center; border-radius: 8px; color: var(--blue); background: var(--blue-soft); }
.title-icon svg { width: 21px; height: 21px; fill: none; stroke: currentColor; stroke-linecap: round; stroke-linejoin: round; stroke-width: 1.7; }
.title-icon.charge-icon { color: #b87812; background: #fff4db; }
.card-title h2 { margin: 0; color: #2d435a; font-size: 16px; }
.card-title p { margin: 3px 0 0; color: #929dab; font-size: 10px; }
.parking-list { padding: 1px 16px 4px; }
.parking-item { padding: 14px 0; border-bottom: 1px solid #edf0f3; }
.parking-item:last-child { border-bottom: 0; }
.parking-item-heading { display: flex; align-items: center; justify-content: space-between; }
.parking-type-summary { display: flex; min-width: 0; align-items: baseline; gap: 8px; }
.parking-type-name { color: #3a4e63; font-size: 13px; }
.parking-type-summary span { color: #8b98a5; font-family: Arial, sans-serif; font-size: 10px; }
.parking-availability { display: flex; align-items: baseline; gap: 4px; }
.parking-availability span { color: #718295; font-size: 10px; }
.parking-availability strong { color: var(--green); font-family: Arial, sans-serif; font-size: 21px; line-height: 1; }
.parking-progress { height: 10px; margin-top: 9px; overflow: hidden; border-radius: 999px; background: #e5eaf0; }
.parking-progress i { display: block; height: 100%; border-radius: inherit; background: linear-gradient(90deg, #4d91ca, var(--blue)); transition: width 0.5s ease; }
.empty-state { padding: 30px 20px; text-align: center; }
.loading-mark { display: block; width: 30px; height: 30px; box-sizing: border-box; margin: 0 auto 10px; border: 3px solid #dce5ee; border-top-color: var(--blue); border-radius: 50%; }
.loading-mark.active { animation: spin 0.9s linear infinite; }
.empty-state strong { color: #637487; font-size: 13px; }
.empty-state p { margin: 4px 0 0; color: #9aa4af; font-size: 10px; }

.charging-layout { display: grid; grid-template-columns: 112px minmax(0, 1fr); gap: 10px; padding: 14px 16px 16px; }
.charge-total-card { display: flex; min-height: 118px; align-items: center; flex-direction: column; justify-content: center; border: 1px solid #dce4ec; border-radius: 10px; background: #f4f8fc; text-align: center; }
.charge-total-card strong { color: var(--blue-dark); font-family: Arial, sans-serif; font-size: 35px; line-height: 1; }
.charge-total-card span { margin-top: 7px; color: #708195; font-size: 10px; }
.charge-detail-list { display: grid; gap: 8px; }
.charge-detail-item { display: flex; align-items: center; justify-content: space-between; padding: 9px 11px; border: 1px solid #e1e6eb; border-radius: 10px; background: #fff; }
.charge-vehicle { display: flex; align-items: center; gap: 8px; }
.charge-vehicle svg { width: 29px; height: 29px; fill: none; stroke: var(--blue); stroke-linecap: round; stroke-linejoin: round; stroke-width: 1.5; }
.charge-vehicle span, .charge-use span { display: block; color: #7d8b99; font-size: 9px; }
.charge-vehicle strong { display: block; margin-top: 2px; color: #334c65; font-family: Arial, sans-serif; font-size: 18px; }
.charge-use { text-align: center; }
.charge-use strong { display: block; margin-top: 2px; color: var(--green); font-family: Arial, sans-serif; font-size: 19px; }

.error-notice { display: flex; align-items: center; gap: 9px; margin-bottom: 14px; padding: 11px 12px; border: 1px solid #efc9ca; border-left: 3px solid #c73538; border-radius: 8px; color: #9d373a; background: #fff4f4; }
.error-notice svg { flex: 0 0 20px; width: 20px; height: 20px; fill: none; stroke: currentColor; stroke-linecap: round; stroke-linejoin: round; stroke-width: 1.7; }
.error-notice strong { display: block; font-size: 12px; }
.error-notice p { margin: 3px 0 0; font-size: 10px; }
.friendly-notice { display: flex; align-items: flex-start; gap: 9px; padding: 12px 13px; border-radius: 9px; color: #5d7186; background: #e9f2fa; }
.friendly-notice svg { flex: 0 0 18px; width: 18px; height: 18px; margin-top: 1px; fill: none; stroke: var(--blue); stroke-linecap: round; stroke-linejoin: round; stroke-width: 1.7; }
.friendly-notice p { margin: 0; font-size: 10px; line-height: 1.65; }
.friendly-notice strong { color: #315675; }
.page-footer { padding: 0 20px calc(22px + env(safe-area-inset-bottom)); color: #95a0aa; font-size: 10px; text-align: center; }

@keyframes spin { to { transform: rotate(360deg); } }

@media (max-width: 360px) {
  .page-header { padding-right: 16px; padding-left: 16px; }
  .header-main h1 { font-size: 23px; }
  .charging-layout { grid-template-columns: 96px minmax(0, 1fr); padding-right: 12px; padding-left: 12px; }
  .charge-vehicle svg { width: 24px; height: 24px; }
}
</style>
