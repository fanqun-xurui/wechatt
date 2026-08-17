<template>
  <div class="lost-found-container">
    <div class="gov-top-bar"></div>

    <header class="header">
      <div class="title-wrapper">
        <el-icon class="title-icon"><Memo /></el-icon>
        <h1>失物招领公示</h1>
      </div>
      <p class="subtitle">物归原主 · 传递温暖 · 构建和谐社会</p>
    </header>

    <!-- 搜索栏 -->
    <div class="search-bar">
      <el-input
        v-model="searchName"
        placeholder="请输入物品名称进行搜索..."
        :prefix-icon="Search"
        clearable
        @clear="handleSearch"
        @keyup.enter="handleSearch"
      >
        <template #append>
          <el-button @click="handleSearch">搜索</el-button>
        </template>
      </el-input>
    </div>

    <!-- 卡片列表 -->
    <div class="list-wrapper" v-loading="loading">
      <el-empty v-if="!loading && !dataList.length" description="暂无失物信息" />
      <div v-for="item in dataList" :key="item.id" class="lost-card" @click="goDetail(item)">
        <div class="card-cover">
          <el-image v-if="item.photo" :src="item.photo" fit="cover" style="width:90px;height:90px;border-radius:10px;">
            <template #error><div class="cover-ph">暂无图片</div></template>
          </el-image>
          <div v-else class="cover-ph">暂无图片</div>
        </div>
        <div class="card-info">
          <div class="item-name">{{ item.name || '未命名物品' }}</div>
          <div class="item-loc"><el-icon><Location /></el-icon> {{ item.location || '暂无地点' }}</div>
          <div class="item-time"><el-icon><Clock /></el-icon> {{ formatDate(item.time) }}</div>
          <div class="item-status">
            <el-tag :type="item.status==='待认领'?'warning':'success'" size="small">{{ item.status || '未知' }}</el-tag>
          </div>
        </div>
      </div>
    </div>

    <!-- 详情抽屉 — 手机比例 -->
    <el-drawer v-model="showDetail" title="物品详情" direction="btt" size="70%" class="phone-drawer">
      <div v-if="detail">
        <!-- 大图轮播 -->
        <div class="detail-carousel" v-if="allImages.length > 0">
          <el-carousel :interval="0" arrow="always" height="260px" indicator-position="none">
            <el-carousel-item v-for="(img, idx) in allImages" :key="idx">
              <SafeImage :src="img" class="detail-image" @click="openPreview(idx)" />
            </el-carousel-item>
          </el-carousel>
        </div>
        <div v-else class="cover-ph" style="width:100%;height:200px;border-radius:12px;display:flex;align-items:center;justify-content:center;background:#e8ecf1;">暂无图片</div>

        <div class="detail-info">
          <h2 style="font-weight:700;">{{ detail.name }}</h2>
          <div class="detail-item"><span class="detail-label">拾取地点</span><span class="detail-value">{{ detail.location || '暂无' }}</span></div>
          <div class="detail-item"><span class="detail-label">拾取时间</span><span class="detail-value">{{ formatDate(detail.time) }}</span></div>
          <div class="detail-item"><span class="detail-label">状态</span><span class="detail-value"><el-tag :type="detail.status==='待认领'?'warning':'success'" size="small">{{ detail.status }}</el-tag></span></div>
        </div>
      </div>
    </el-drawer>

    <!-- 分页 -->
    <div class="pagination-wrapper">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="totalNum"
        layout="prev, pager, next"
        background
        small
        @current-change="handlePageChange"
      />
    </div>

    <footer class="footer">
      <div class="divider"></div>
      <p>温馨提示：认领物品请联系管理处，核实身份后方可领取</p>
      <p class="copyright">© 电子政务平台失物招领</p>
    </footer>

    <!-- 全屏图片预览 -->
    <div v-if="previewVisible" class="img-preview-overlay" @click="previewVisible=false">
      <img :src="previewSrc" alt="预览图片" class="img-preview-content" @click.stop @error="handlePreviewError" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Search, Memo, Location, Clock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'
import SafeImage from '@/components/SafeImage.vue'

const dataList = ref([])
const loading = ref(false)
const searchName = ref('')
const currentPage = ref(1)
const pageSize = ref(10)
const totalNum = ref(0)

const detail = ref(null)
const showDetail = ref(false)
const previewVisible = ref(false)
const previewSrc = ref('')

const allImages = computed(() => {
  if (!detail.value) return []
  const list = []
  if (Array.isArray(detail.value.imageUrls)) {
    detail.value.imageUrls.forEach(url => { if (url && !list.includes(url)) list.push(url) })
  }
  if (!list.length && detail.value.photo) list.push(detail.value.photo)
  if (!Array.isArray(detail.value.imageUrls) && detail.value.images) {
    try {
      const imgs = typeof detail.value.images === 'string' ? JSON.parse(detail.value.images) : detail.value.images
      if (Array.isArray(imgs)) imgs.forEach(url => { if (url && !list.includes(url)) list.push(url) })
    } catch { /* ignore parse error */ }
  }
  return list
})

function goDetail(row) {
  detail.value = row
  showDetail.value = true
}

function openPreview(idx) {
  previewSrc.value = allImages.value[idx] || ''
  previewVisible.value = true
}

function handlePreviewError() {
  previewVisible.value = false
  ElMessage.error('图片暂时无法加载，请稍后重试')
}

const fetchData = async () => {
  loading.value = true
  try {
    const response = await axios.get('/api/v1/public/foundNotice/list', {
      params: {
        pageNum: currentPage.value,
        pageSize: pageSize.value,
        name: searchName.value
      }
    })
    const res = response.data
    if (res.code === 200) {
      dataList.value = res.data?.records || res.data || []
      totalNum.value = res.paging?.total || res.data?.total || 0
    } else {
      ElMessage.error(res.message || '获取数据失败')
    }
  } catch {
    ElMessage.error('网络请求失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  currentPage.value = 1
  fetchData()
}

const handlePageChange = (val) => {
  currentPage.value = val
  fetchData()
}

const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return dateStr.replace('T', ' ').substring(0, 16)
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.lost-found-container {
  max-width: 480px;
  margin: 0 auto;
  background: #f5f7fa;
  min-height: 100vh;
  padding-bottom: 30px;
}

.gov-top-bar {
  height: 4px;
  background: linear-gradient(90deg, #1b3a6d 0%, #2c5ba9 100%);
}

.header {
  text-align: center;
  padding: 20px 15px;
  background: #fff;
}

.title-wrapper {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.title-icon {
  font-size: 24px;
  color: #1b3a6d;
}

.header h1 {
  font-size: 1.3rem;
  color: #1d2129;
  margin: 0;
  font-weight: 700;
}

.subtitle {
  font-size: 0.8rem;
  color: #909399;
  margin-top: 4px;
}

.search-bar {
  margin: 0 14px 12px;
  padding-top: 10px;
}

.list-wrapper {
  padding: 4px 14px;
}

.lost-card {
  display: flex;
  gap: 12px;
  background: #fff;
  border-radius: 12px;
  padding: 12px;
  margin-bottom: 10px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
  cursor: pointer;
  transition: transform 0.15s;
}
.lost-card:active {
  transform: scale(0.98);
}

.card-cover {
  flex: 0 0 90px;
}

.cover-ph {
  width: 90px;
  height: 90px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #e8ecf1;
  color: #bcc0c8;
  font-size: 11px;
}

.card-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  min-width: 0;
}

.item-name {
  font-size: 15px;
  font-weight: 700;
  color: #1a1a1a;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-loc {
  font-size: 12px;
  color: #888;
  display: flex;
  align-items: center;
  gap: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.item-time {
  font-size: 12px;
  color: #888;
  display: flex;
  align-items: center;
  gap: 4px;
}

.item-status {
  display: flex;
  align-items: center;
}

/* 详情抽屉 */
.detail-carousel {
  margin-bottom: 12px;
}
.detail-image {
  height: 260px;
  border-radius: 12px;
  cursor: pointer;
}
.detail-carousel :deep(.el-carousel__arrow) {
  background: rgba(0,0,0,0.3);
  border-radius: 50%;
  width: 32px;
  height: 32px;
}

.detail-info h2 {
  font-size: 18px;
  margin: 0 0 4px;
}

.detail-item {
  display: flex;
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
}
.detail-label {
  width: 80px;
  flex-shrink: 0;
  color: #888;
  font-size: 14px;
}
.detail-value {
  flex: 1;
  color: #333;
  font-size: 14px;
  word-break: break-all;
}

.img-preview-overlay {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0,0,0,0.92);
  z-index: 9999;
  display: flex;
  align-items: center;
  justify-content: center;
}
.img-preview-content {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  pointer-events: none;
  user-select: none;
  -webkit-user-select: none;
}

/* 手机比例 */
:deep(.phone-drawer) {
  max-width: 480px;
  margin: 0 auto;
}

.pagination-wrapper {
  margin-top: 16px;
  display: flex;
  justify-content: center;
}

:deep(.el-pagination.is-background .el-pager li:not(.is-disabled).is-active) {
  background-color: #1b3a6d;
}

:deep(.el-button) {
  background-color: #1b3a6d;
  color: white;
}

.footer {
  text-align: center;
  margin-top: 30px;
}

.divider {
  height: 1px;
  background: #dcdfe6;
  width: 60%;
  margin: 0 auto 12px;
}

.footer p {
  color: #606266;
  font-size: 0.75rem;
}

.copyright {
  color: #909399 !important;
}
</style>
