<template>
  <!-- 模拟手机容器：在电脑上也会显示为手机比例 -->
  <div class="mobile-container">

    <!-- 1. 顶部区域：使用 img0/img.png -->
    <div class="header-banner">
      <img src="/img0/img.png" class="banner-img" />
    </div>

    <!-- 2. 内容主体 -->
    <div class="main-body">

      <!-- 车客流情况模块 -->
      <section class="module-section">
        <div class="module-title">
          <span class="text">车客流情况</span>
          <button
            class="refresh-btn"
            type="button"
            :disabled="refreshing"
            :aria-label="refreshing ? '数据刷新中' : '刷新数据'"
            @click="refresh"
          >
            <el-icon :class="{ 'is-refreshing': refreshing }"><RefreshRight /></el-icon>
            <span>{{ refreshing ? '刷新中' : '刷新' }}</span>
          </button>
        </div>

        <div class="card-stack">
          <!-- 网约车：使用 img0/cont1.png -->
          <div class="card-item bg-netcar">
            <div class="info-content">
              <div class="label">网约车上客点车辆排队数</div>
              <div class="data-row">
                <span class="unit">排队车辆</span>
                <span class="value color-blue">{{ data.netCarQueue }}</span>
              </div>
            </div>
          </div>

          <!-- 出租车：使用 img0/cont2.png -->
          <div class="card-item bg-taxi">
            <div class="info-content">
              <div class="label">出租车上客点车辆排队数</div>
              <div class="data-row">
                <span class="unit">排队车辆</span>
                <span class="value color-green">{{ data.taxiQueue }}</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- 停车场泊位情况模块 -->
      <section class="module-section mt-30">
        <div class="module-title">
          <span class="text">停车场泊位情况</span>
        </div>

        <div class="parking-grid">
          <!-- 全部 -->
          <div class="p-box p-blue">
            <div class="p-top">
              <img src="https://cdn-icons-png.flaticon.com/512/744/744465.png" class="p-icon" />
              <div class="p-total">
                <div class="num color-blue">{{ data.parkingTotal }}</div>
                <div class="tag">全部停车位</div>
              </div>
            </div>
            <div class="p-bottom">
              <div class="p-sub"><span>{{ data.p1Name }}</span><b>{{ data.p1Total }}</b></div>
              <div class="p-sub"><span>{{ data.p2Name }}</span><b>{{ data.p2Total }}</b></div>
            </div>
          </div>

          <!-- 已用 -->
          <div class="p-box p-orange">
            <div class="p-top">
              <img src="https://cdn-icons-png.flaticon.com/512/744/744465.png" class="p-icon f-orange" />
              <div class="p-total">
                <div class="num color-orange">{{ data.parkingUsed }}</div>
                <div class="tag">已用停车位</div>
              </div>
            </div>
            <div class="p-bottom">
              <div class="p-sub"><span>{{ data.p1Name }}</span><b>{{ data.p1Used }}</b></div>
              <div class="p-sub"><span>{{ data.p2Name }}</span><b>{{ data.p2Used }}</b></div>
            </div>
          </div>

          <!-- 空闲 -->
          <div class="p-box p-green">
            <div class="p-top">
              <img src="https://cdn-icons-png.flaticon.com/512/744/744465.png" class="p-icon f-green" />
              <div class="p-total">
                <div class="num color-green">{{ data.parkingFree }}</div>
                <div class="tag">空闲停车位</div>
              </div>
            </div>
            <div class="p-bottom">
              <div class="p-sub"><span>{{ data.p1Name }}</span><b>{{ data.p1Free }}</b></div>
              <div class="p-sub"><span>{{ data.p2Name }}</span><b>{{ data.p2Free }}</b></div>
            </div>
          </div>
        </div>
      </section>

    </div>
  </div>
</template>

<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { RefreshRight } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const defaultData = Object.freeze({
  // 蓝卡心跳协议不提供客流排队数；没有独立数据源时明确显示暂无数据。
  netCarQueue: '--',
  taxiQueue: '--',
  parkingTotal: 0,
  parkingUsed: 0,
  parkingFree: 0,
  p1Total: 0,
  p2Total: 0,
  p1Used: 0,
  p2Used: 0,
  p1Free: 0,
  p2Free: 0,
  p1Name: 'P1',
  p2Name: 'P2'
})

const data = ref({ ...defaultData })
const refreshing = ref(false)
let timer = null

async function loadData() {
  try {
    const { data: response } = await axios.get('/api/v1/public/station/taicang', {
      params: { _: Date.now() }
    })
    if (response.code !== 200 || !response.data) return false

    const station = response.data
    const areas = Object.values(station.garages || {})
    const first = areas[0] || {}
    const second = areas[1] || {}
    data.value = {
      ...defaultData,
      parkingTotal: Number(station.parkingTotal || 0),
      parkingUsed: Number(station.parkingUsed || 0),
      parkingFree: Number(station.parkingFree || 0),
      p1Name: first.name || 'P1',
      p2Name: second.name || 'P2',
      p1Total: Number(first.total || 0),
      p2Total: Number(second.total || 0),
      p1Used: Number(first.used || 0),
      p2Used: Number(second.used || 0),
      p1Free: Number(first.free || 0),
      p2Free: Number(second.free || 0)
    }
    return true
  } catch (error) {
    console.error('Taicang station fetch error:', error)
    return false
  }
}

async function refresh() {
  if (refreshing.value) return
  refreshing.value = true
  const startedAt = Date.now()
  try {
    const success = await loadData()
    const remaining = 500 - (Date.now() - startedAt)
    if (remaining > 0) await new Promise(resolve => setTimeout(resolve, remaining))
    if (success) ElMessage.success('页面数据已重新载入')
    else ElMessage.error('刷新失败，请稍后重试')
  } finally {
    refreshing.value = false
  }
}

onMounted(() => {
  loadData()
  timer = window.setInterval(loadData, 30000)
})

onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<style scoped>
/* PC端模拟手机样式 */
.mobile-container {
  width: 100%;
  max-width: 430px;
  margin: 0 auto;
  min-height: 100vh;
  background-color: #f7f9fb;
  box-shadow: 0 0 20px rgba(0,0,0,0.1);
  position: relative;
  overflow-x: hidden;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
}

.header-banner {
  width: 100%;
  height: 250px;
  position: relative;
}
.banner-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.main-body {
  position: relative;
  margin-top: -20px;
  background: #fff;
  border-radius: 20px 20px 0 0;
  padding: 24px 15px;
  min-height: 500px;
}

.module-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 18px;
}
.module-title .text {
  font-size: 19px;
  font-weight: bold;
  color: #333;
  position: relative;
}
.module-title .text::after {
  content: '';
  position: absolute;
  bottom: -3px;
  left: 0;
  width: 100%;
  height: 4px;
  background-color: #5cc2c2;
  border-radius: 2px;
}
.refresh-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 5px 9px;
  border: 0;
  border-radius: 14px;
  background: #f0f7ff;
  color: #5d8dcc;
  font-size: 12px;
  cursor: pointer;
  transition: background-color 0.2s, color 0.2s;
}
.refresh-btn .el-icon { font-size: 18px; }
.refresh-btn:hover { background: #e3f0ff; color: #2e7afb; }
.refresh-btn:disabled { cursor: wait; opacity: 0.8; }
.refresh-btn .is-refreshing { animation: refresh-spin 0.75s linear infinite; }
@keyframes refresh-spin {
  to { transform: rotate(360deg); }
}

.card-stack { display: flex; flex-direction: column; gap: 12px; }
.card-item {
  height: 100px;
  border-radius: 12px;
  padding: 16px 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-sizing: border-box;
  background-size: 100% 100%;
  background-repeat: no-repeat;
}

.bg-netcar { background-image: url('/img0/cont1.png'); }
.bg-taxi { background-image: url('/img0/cont2.png'); }

.info-content .label { font-size: 15px; color: #333; margin-bottom: 8px; }
.data-row { display: flex; align-items: baseline; }
.unit { font-size: 13px; color: #777; margin-right: 8px; }
.value { font-size: 28px; font-weight: bold; }

.color-blue { color: #2e7afb; }
.color-green { color: #10b67d; }
.color-orange { color: #f26d1a; }

.mt-30 { margin-top: 35px; }
.parking-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}
.p-box {
  padding: 12px 4px;
  border-radius: 10px;
  display: flex;
  flex-direction: column;
}
.p-blue { background: #f0f7ff; }
.p-orange { background: #fff9f0; }
.p-green { background: #f1fef6; }

.p-top { display: flex; align-items: center; margin-bottom: 12px; padding: 0 4px; }
.p-icon { width: 32px; margin-right: 4px; }
.f-orange { filter: hue-rotate(30deg) saturate(1.5); }
.f-green { filter: hue-rotate(110deg) saturate(1.2); }

.p-total .num { font-size: 18px; font-weight: 800; line-height: 1.1; }
.p-total .tag { font-size: 10px; color: #999; transform: scale(0.85); transform-origin: left; white-space: nowrap; }

.p-bottom {
  display: flex;
  justify-content: space-between;
  border-top: 1px solid rgba(0,0,0,0.06);
  padding-top: 10px;
}
.p-sub {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex: 1;
  font-size: 11px;
  color: #aaa;
}
.p-sub b { font-size: 13px; margin-top: 2px; }
.p-blue b { color: #3b82f6; }
.p-orange b { color: #f97316; }
.p-green b { color: #22c55e; }

.p-sub:not(:last-child) {
  border-right: 1px solid rgba(0,0,0,0.1);
}
</style>
