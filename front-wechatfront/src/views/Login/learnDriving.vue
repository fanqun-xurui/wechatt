<template>
  <div class="driving-container">
    <div class="gov-top-bar"></div>

    <header class="header">
      <div class="title-wrapper">
        <h1>太仓驾校查询</h1>
      </div>
    </header>

    <!-- Filter bar -->
    <div class="filter-bar">
      <el-button round @click="showFilter=true">筛选<el-icon><ArrowDown /></el-icon></el-button>
      <el-button round @click="showSort=true">排序<el-icon><ArrowDown /></el-icon></el-button>
    </div>

    <!-- Location tip -->
    <div class="loc-tip" v-if="locMsg">
      <span>{{ locMsg }}</span>
      <a href="javascript:void(0)" @click="getLoc">重新获取</a>
    </div>

    <!-- School list -->
    <div class="list-wrapper" v-loading="loading">
      <el-empty v-if="!loading && !sortedSchools.length" description="暂无匹配的驾校" />
      <div v-for="s in sortedSchools" :key="s.id" class="school-card" @click="goDetail(s.id)">
        <div class="card-cover">
          <el-image v-if="s.cover" :src="s.cover" fit="cover" style="width:105px;height:105px;border-radius:10px;">
            <template #error><div class="cover-ph">暂无封面</div></template>
          </el-image>
          <div v-else class="cover-ph">暂无封面</div>
        </div>
        <div class="card-info">
          <div class="school-name"><span class="name-text">{{ s.name }}</span><span class="dist-badge" v-if="s._dist!=null">{{ fmtDist(s._dist) }}</span></div>
          <div class="addr-text"><el-icon><Location /></el-icon> {{ s.address || '暂无地址信息' }}</div>
          <div class="rating-text"><el-icon><StarFilled /></el-icon> {{ (s.rating||0).toFixed(1) }} 分</div>
          <div class="phone-text" v-if="s.phone"><el-icon><Phone /></el-icon> {{ s.phone }}</div>
        </div>
      </div>
    </div>

    <!-- Filter popup -->
    <el-dialog v-model="showFilter" title="筛选条件" width="92%" top="12vh" class="phone-dialog" @close="loadData">
      <p class="fl-label">区镇选择</p>
      <div class="opt-grid">
        <span class="opt-chip" :class="{on:selTowns.length===0}" @click="selTowns=[]">全部</span>
        <span class="opt-chip" v-for="t in towns" :key="t" :class="{on:selTowns.includes(t)}" @click="toggleTown(t)">{{ t }}</span>
      </div>
      <p class="fl-label" style="margin-top:16px;">驾照类型</p>
      <div class="opt-grid">
        <span class="opt-chip" :class="{on:selLicenses.length===0}" @click="selLicenses=[]">全部</span>
        <span class="opt-chip" v-for="l in licenses" :key="l" :class="{on:selLicenses.includes(l)}" @click="toggleLicense(l)">{{ l }}</span>
      </div>
      <div style="display:flex;gap:12px;margin-top:20px;">
        <el-button style="flex:1;" @click="selTowns=[];selLicenses=[]">重置</el-button>
        <el-button style="flex:1;" type="primary" @click="showFilter=false">查看结果</el-button>
      </div>
    </el-dialog>

    <!-- Sort popup -->
    <el-dialog v-model="showSort" title="排序方式" width="92%" top="12vh" class="phone-dialog" @opened="prevSort=sb">
      <div class="opt-grid"><span class="opt-chip" :class="{on:sb==='rating'}" @click="setSort('rating')">评分优先</span><span class="opt-chip" :class="{on:sb==='distance'}" @click="setSort('distance')">距离优先</span></div>
      <div style="display:flex;gap:12px;margin-top:20px;"><el-button style="flex:1;" @click="sb=prevSort;showSort=false">取消</el-button><el-button style="flex:1;" type="primary" @click="showSort=false">确定</el-button></div>
    </el-dialog>

    <!-- Detail drawer -->
    <el-drawer v-model="showDetail" title="" direction="btt" size="70%" class="phone-drawer">
      <div v-if="detail" style="position:relative; padding-top:36px;">
        <!-- 关闭按钮 -->
        <span class="detail-close-btn" @click="showDetail=false">✕</span>
        <!-- 大图轮播 -->
        <div class="detail-carousel" v-if="allImages.length > 0">
          <el-carousel :interval="0" arrow="always" height="270px" indicator-position="none">
            <el-carousel-item v-for="(img, idx) in allImages" :key="idx">
              <SafeImage :src="img" class="detail-image" @click="openPreview(idx)" />
            </el-carousel-item>
          </el-carousel>
        </div>
        <div v-else class="cover-ph" style="width:100%;height:200px;border-radius:12px;display:flex;align-items:center;justify-content:center;background:#e8ecf1;">暂无封面</div>
        <div class="detail-info">
          <h2 style="font-weight:700;">{{ detail.name }}</h2>
          <div style="margin:8px 0;"><span style="color:#b22222;font-weight:700;font-size:16px;">★ {{ (detail.rating||0).toFixed(1) }}</span></div>
          <div class="detail-item">
            <span class="detail-label">驾校类型</span>
            <span class="detail-value license-tags" v-if="detail.licenseTypes?.length">
              <el-tag v-for="type in detail.licenseTypes" :key="type" size="small" type="primary">{{ type }}</el-tag>
            </span>
            <span class="detail-value" v-else>暂无</span>
          </div>
          <div class="detail-item" v-if="detail.address"><span class="detail-label">地址</span><span class="detail-value">{{ detail.address || '暂无' }}</span></div>
          <div class="detail-item" v-if="detail.phone"><span class="detail-label">电话</span><a class="detail-value phone-link" :href="'tel:'+detail.phone">{{ detail.phone }}</a></div>
          <div class="detail-item" v-if="detail.description"><span class="detail-label">介绍</span><span class="detail-value">{{ detail.description || '暂无介绍' }}</span></div>
          <el-button v-if="detail.latitude && detail.longitude" type="primary" round block @click="openNav" style="margin-top:16px;">导航去这里</el-button>
        </div>
      </div>
    </el-drawer>

    <footer class="footer"><p>温馨提示：合理安排练车时间，保持良好学车心态！</p></footer>

    <!-- 自定义全屏图片预览 -->
    <div v-if="previewVisible" class="img-preview-overlay" @click="previewVisible=false">
      <img :src="previewSrc" alt="预览图片" class="img-preview-content" @click.stop @error="handlePreviewError" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ArrowDown, Location, Phone, StarFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import SafeImage from '@/components/SafeImage.vue'

// 【重要配置】请在此处填入您在腾讯地图开放平台（lbs.qq.com）申请的公网 Key
// 若未配置，代码会降级并使用估算 IP 定位，以保证基本功能的可用性
const TENCENT_MAP_KEY = import.meta.env.VITE_TENCENT_MAP_KEY || ''

const loading = ref(false)
const schools = ref([])
const allSchools = ref([])
const towns = ref([])
const licenses = ref([])
const selTowns = ref([])
const selLicenses = ref([])
const sb = ref('rating')
const prevSort = ref('rating')
const showFilter = ref(false)
const showSort = ref(false)
const detail = ref(null)
const showDetail = ref(false)
const previewVisible = ref(false)
const previewSrc = ref('')

function openPreview(idx) {
  previewSrc.value = allImages.value[idx] || ''
  previewVisible.value = true
}

function handlePreviewError() {
  previewVisible.value = false
  ElMessage.error('图片暂时无法加载，请稍后重试')
}

const allImages = computed(() => {
  if (!detail.value) return []
  const list = []
  if (detail.value.cover) list.push(detail.value.cover)
  if (detail.value.images?.length) {
    detail.value.images.forEach(img => {
      const url = typeof img === 'string' ? img : img.url
      if (url && !list.includes(url)) list.push(url)
    })
  }
  return list
})

const uLat = ref(null)
const uLng = ref(null)
const locReady = ref(false)
const locMsg = ref('')

function toggleTown(t) {
  const idx = selTowns.value.indexOf(t)
  if (idx >= 0) selTowns.value.splice(idx, 1)
  else selTowns.value.push(t)
}

function toggleLicense(l) {
  const idx = selLicenses.value.indexOf(l)
  if (idx >= 0) selLicenses.value.splice(idx, 1)
  else selLicenses.value.push(l)
}

const filteredSchools = computed(() => {
  let list = allSchools.value
  if (selTowns.value.length > 0) {
    list = list.filter(s => selTowns.value.includes(s.town))
  }
  if (selLicenses.value.length > 0) {
    list = list.filter(s => {
      if (!s.types || !s.types.length) return false
      return s.types.some(t => selLicenses.value.includes(t))
    })
  }
  return list
})

const sortedSchools = computed(() => {
  let list = [...filteredSchools.value]
  if (locReady.value) {
    list.forEach(s => {
      if (s.lat != null && s.lng != null) {
        s._dist = haversine(uLat.value, uLng.value, s.lat, s.lng)
      } else {
        s._dist = null
      }
    })
  }
  if (sb.value === 'distance' && locReady.value) {
    list.sort((a, b) => (a._dist ?? Infinity) - (b._dist ?? Infinity))
  } else {
    list.sort((a, b) => (b.rating || 0) - (a.rating || 0))
  }
  return list
})

function haversine(lat1, lng1, lat2, lng2) {
  const R = 6371000
  const dLat = (lat2 - lat1) * Math.PI / 180
  const dLng = (lng2 - lng1) * Math.PI / 180
  const a = Math.sin(dLat / 2) ** 2 + Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) * Math.sin(dLng / 2) ** 2
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
}

function fmtDist(m) {
  if (m == null || isNaN(m)) return ''
  return m < 1000 ? Math.round(m) + 'm' : (m / 1000).toFixed(1) + 'km'
}

// 动态加载腾讯地图定位脚本
function loadTencentScript() {
  return new Promise((resolve, reject) => {
    if (window.qq && window.qq.maps && window.qq.maps.Geolocation) {
      resolve()
      return
    }
    const script = document.createElement('script')
    script.type = 'text/javascript'
    script.src = 'https://3gimg.qq.com/lightmap/components/geolocation/geolocation.min.js'
    script.onload = resolve
    script.onerror = reject
    document.head.appendChild(script)
  })
}

// 腾讯地图定位核心逻辑
async function getLoc() {
  locMsg.value = '正在请求定位...'
  try {
    await loadTencentScript()

    // 若未填 Key，直接降级至轻量 IP 估算，不触发腾讯精确定位错误
    if (!TENCENT_MAP_KEY || TENCENT_MAP_KEY === 'YOUR_TENCENT_MAP_KEY') {
      locMsg.value = '检测到定位 Key 未配置，正在通过公网 IP 估算位置...'
      await fallbackIpLoc()
      return
    }

    const geolocation = new window.qq.maps.Geolocation(TENCENT_MAP_KEY, 'driving-school-app')

    geolocation.getLocation(
      (position) => {
        // 定位成功 (GPS 或 WiFi 混合定位)
        uLat.value = position.lat
        uLng.value = position.lng
        locReady.value = true
        sb.value = 'distance'
        locMsg.value = `定位成功：当前在 [${position.city || ''}${position.district || ''}]`
        setTimeout(() => { locMsg.value = '' }, 4000)
      },
      (_err) => {
        // 混合定位失败，自动调用腾讯 IP 粗略定位
        geolocation.getIpLocation(
          (ipPos) => {
            uLat.value = ipPos.lat
            uLng.value = ipPos.lng
            locReady.value = true
            sb.value = 'distance'
            locMsg.value = '精确定位受阻，已通过 IP 为您估算距离'
            setTimeout(() => { locMsg.value = '' }, 4000)
          },
          () => {
            // IP 定位也失败时
            locReady.value = false
            sb.value = 'rating'
            locMsg.value = '定位失败，已切换为评分排序'
          }
        )
      },
      { timeout: 8000, failTip: false }
    )
  } catch {
    // 脚本加载失败或网络异常，降级至公网 IP 接口
    await fallbackIpLoc()
  }
}

// 基础 IP 降级备用定位
async function fallbackIpLoc() {
  try {
    const response = await axios.get('https://ipapi.co/json/', { timeout: 4000 })
    if (response.data && response.data.latitude && response.data.longitude) {
      uLat.value = response.data.latitude
      uLng.value = response.data.longitude
      locReady.value = true
      sb.value = 'distance'
      locMsg.value = '已通过网络 IP 匹配位置（请配置腾讯 Key 以提高精确度）'
      setTimeout(() => { locMsg.value = '' }, 5000)
    } else {
      throw new Error('IP location not available')
    }
  } catch {
    locReady.value = false
    sb.value = 'rating'
    locMsg.value = '暂无法获取定位，已默认为您按评分排序'
  }
}

function setSort(v) {
  if (v === 'distance' && !locReady.value) {
    getLoc()
    return
  }
  sb.value = v
}

async function loadData() {
  loading.value = true
  try {
    const { data: res } = await axios.get('/api/v1/public/schools/list')
    allSchools.value = res.data?.schools || []
    schools.value = allSchools.value
  } catch {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

async function loadFilters() {
  try {
    const { data: res } = await axios.get('/api/v1/public/schools/filters')
    towns.value = res.data?.towns || []
    licenses.value = res.data?.license_types || []
  } catch { /* ignore */ }
}

async function goDetail(id) {
  try {
    const { data: res } = await axios.get('/api/v1/public/schools/detail/' + id)
    if (res.data?.success) {
      detail.value = res.data.school
      showDetail.value = true
    } else {
      ElMessage.error('驾校不存在')
    }
  } catch {
    ElMessage.error('加载失败')
  }
}

function openNav() {
  if (!detail.value) return
  const { latitude, longitude, name, address } = detail.value
  if (latitude != null && longitude != null) {
    window.open('https://apis.map.qq.com/uri/v1/marker?marker=coord:' + latitude + ',' + longitude + ';title:' + encodeURIComponent(name) + ';addr:' + encodeURIComponent(address || '') + '&referer=driving-school-app', '_blank')
  }
}

onMounted(() => {
  getLoc()
  loadFilters()
  loadData()
})
</script>

<style scoped>
.driving-container { max-width:480px; margin:0 auto; background:#f5f7fa; min-height:100vh; padding-bottom:30px; }
.gov-top-bar { height:4px; background:linear-gradient(90deg,#409eff 0%,#0052d9 100%); }
.header { text-align:center; padding:20px 15px; background:#fff; }
.header h1 { font-size:1.3rem; color:#1d2129; margin:0; }

.filter-bar { display:flex; justify-content:space-around; padding:10px 20px; background:#fff; position:sticky; top:0; z-index:50; border-bottom:1px solid #eee; }
.loc-tip { display:flex; align-items:center; gap:8px; padding:8px 16px; margin:8px 14px 0; background:#fffbe6; border:1px solid #ffe58f; border-radius:8px; font-size:12px; color:#8c6e00; }
.loc-tip a { color:#1677ff; margin-left:auto; white-space:nowrap; text-decoration:none; }
.list-wrapper { padding:8px 14px; }
.school-card { display:flex; gap:12px; background:#fff; border-radius:12px; padding:12px; margin-bottom:10px; box-shadow:0 2px 8px rgba(0,0,0,0.04); cursor:pointer; transition:transform 0.15s; }
.school-card:active { transform:scale(0.98); }
.card-cover { flex:0 0 105px; }
.cover-ph { width:105px; height:105px; border-radius:10px; display:flex; align-items:center; justify-content:center; background:#e8ecf1; color:#bcc0c8; font-size:11px; }
.card-info { flex:1; display:flex; flex-direction:column; justify-content:space-between; min-width:0; }
.school-name { font-size:15px; font-weight:700; color:#1a1a1a; display:flex; align-items:center; min-width:0; }
.name-text { overflow:hidden; text-overflow:ellipsis; white-space:nowrap; flex-shrink:1; }
.dist-badge { font-size:11px; color:#1677ff; background:#e6f4ff; padding:1px 8px; border-radius:10px; margin-left:6px; font-weight:400; flex-shrink:0; white-space:nowrap; }
.addr-text { font-size:12px; color:#888; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; display:flex; align-items:center; gap:4px; }
.rating-text { font-size:14px; color:#b22222; font-weight:600; display:flex; align-items:center; gap:4px; }
.phone-text { font-size:12px; color:#666; display:flex; align-items:center; gap:4px; }
.fl-label { font-size:13px; color:#888; margin-bottom:8px; font-weight:500; }
.opt-grid { display:flex; flex-wrap:wrap; gap:8px; }
.opt-chip { padding:6px 14px; border-radius:16px; background:#f3f4f6; font-size:13px; color:#444; cursor:pointer; border:1.5px solid transparent; user-select:none; }
.opt-chip.on { background:#e6f4ff; color:#1677ff; border-color:#1677ff; font-weight:500; }
.detail-close-btn {
  position: absolute; top: 4px; right: 4px; z-index: 10;
  width: 28px; height: 28px; border-radius: 50%;
  background: rgba(0,0,0,0.5); color: #fff;
  display: flex; align-items: center; justify-content: center;
  font-size: 16px; cursor: pointer;
}
.detail-carousel { margin-bottom:12px; }
.detail-image { height:270px; border-radius:12px; cursor:pointer; }
.detail-carousel :deep(.el-carousel__arrow) { background:rgba(0,0,0,0.3); border-radius:50%; width:32px; height:32px; }
.detail-carousel :deep(.el-carousel__arrow:hover) { background:rgba(0,0,0,0.5); }
.detail-info h2 { font-size:18px; margin:0 0 4px; }
.detail-item { display:flex; padding:10px 0; border-bottom:1px solid #f0f0f0; }
.detail-label { width:80px; flex-shrink:0; color:#888; font-size:14px; }
.detail-value { flex:1; color:#333; font-size:14px; word-break:break-all; }
.license-tags { display:flex; flex-wrap:wrap; gap:6px; }
.phone-link { color:#1677ff; text-decoration:none; }
.footer { text-align:center; margin-top:16px; font-size:12px; color:#999; }
/* 自定义全屏图片预览 */
.img-preview-overlay { position:fixed; top:0; left:0; right:0; bottom:0; background:rgba(0,0,0,0.92); z-index:9999; display:flex; align-items:center; justify-content:center; }
.img-preview-content { max-width:100%; max-height:100%; object-fit:contain; pointer-events:none; user-select:none; -webkit-user-select:none; }
:deep(.phone-drawer) { max-width:480px; margin:0 auto; }
:deep(.phone-drawer .el-drawer__header) { display:none; margin-bottom:0; padding:0; }
:deep(.phone-drawer .el-drawer__body) { padding-top:12px; }
:deep(.phone-dialog) { max-width:480px; margin:0 auto; }
</style>
