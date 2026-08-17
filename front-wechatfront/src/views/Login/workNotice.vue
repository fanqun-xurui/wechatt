<template>
  <div class="emergency-container">
    <!-- 顶部装饰条 -->
    <div :class="['gov-top-bar', viewMode === 'detail' ? 'bg-red' : 'bg-blue']"></div>

    <!-- ================= 列表视图 ================= -->
    <div v-if="viewMode === 'list'" class="view-list">
      <header class="header">
        <div class="title-wrapper">
          <el-icon class="title-icon"><BellFilled /></el-icon>
          <h1>水运服务公告栏</h1>
        </div>
        <p class="subtitle">权威发布 · 实时更新</p>
      </header>

      <!-- 搜索区 -->
      <div class="search-section">
        <el-input
          v-model="queryParams.title"
          placeholder="输入关键词搜索公告..."
          class="custom-search"
          clearable
          @clear="handleSearch"
          @keyup.enter="handleSearch"
        >
          <template #append>
            <el-button @click="handleSearch"><el-icon><Search /></el-icon></el-button>
          </template>
        </el-input>
      </div>

      <!-- 数据列表 -->
      <div class="table-wrapper" v-loading="loading">
        <div v-if="list && list.length > 0" class="notice-list">
          <div
            v-for="item in list"
            :key="item.id"
            class="notice-item"
            @click="handleGoDetail(item.id)"
          >
            <div class="item-left">
              <div class="item-title-row">
                <el-tag v-if="item.isTop === 1" size="small" type="danger" effect="dark" class="mini-tag">置顶</el-tag>
                <el-tag v-if="item.type === '1'" size="small" type="warning" class="mini-tag">紧急</el-tag>
                <span class="notice-title" :class="{ 'is-top-text': item.isTop === 1 }">{{ item.title }}</span>
              </div>
              <div class="item-meta">
                <span class="author"><el-icon><User /></el-icon> {{ item.name }}</span>
                <span class="time"><el-icon><Clock /></el-icon> {{ formatDate(item.time) }}</span>
              </div>
            </div>
            <el-icon class="arrow-icon"><ArrowRight /></el-icon>
          </div>
        </div>

        <el-empty v-else description="暂无公告记录" />

      </div>

      <!-- 分页 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          :page-size="queryParams.pageSize"
          :total="total"
          layout="prev, pager, next"
          background
          small
          @current-change="handlePageChange"
        />
      </div>
    </div>

    <!-- ================= 详情视图 ================= -->
    <div v-else-if="viewMode === 'detail'" class="view-detail">
      <div class="detail-card" v-loading="loading">
        <template v-if="detailData">
          <h1 class="detail-title">{{ detailData.title }}</h1>

          <div class="detail-info-bar">
            <div class="info-item">
              <span class="label">发布人：</span>
              <span class="value">{{ detailData.name }}</span>
            </div>
            <div class="info-item">
              <span class="label">发布时间：</span>
              <span class="value">{{ detailData.time }}</span>
            </div>
            <div class="info-item">
              <el-tag size="small" :type="detailData.type === '1' ? 'danger' : 'info'">
                {{ detailData.type === '1' ? '紧急' : '普通' }}
              </el-tag>
            </div>
          </div>

          <el-divider>
            <el-icon><Document /></el-icon> 正文
          </el-divider>

          <div class="detail-content" v-html="detailData.content"></div>

          <div class="action-bar">
            <el-button type="primary" plain @click="handleBackToList">
              返回公告列表
            </el-button>
          </div>
        </template>
      </div>
    </div>

    <footer class="footer">
      <div class="divider"></div>
      <p class="copyright">© 太仓市交通运输局 · 水运服务平台</p>
    </footer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { BellFilled, Search, ArrowRight, User, Clock, Document } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import axios from 'axios'

const viewMode = ref('list')
const loading = ref(false)
const list = ref([])
const total = ref(0)
const detailData = ref(null)

const API_BASE = '/api/v1/public/workNotice'

const queryParams = ref({
  pageNum: 1,
  pageSize: 10,
  title: ''
})

const fetchList = async () => {
  loading.value = true
  try {
    const res = await axios.get(`${API_BASE}/list`, { params: queryParams.value })
    if (res.data.code === 200) {
      list.value = res.data.data || []
      if (res.data.paging) {
        total.value = res.data.paging.total
      }
    } else {
      ElMessage.error(res.data.message || '加载失败')
    }
  } catch (error) {
    console.error('API Error:', error)
    ElMessage.error('网络请求异常，请检查后端服务')
  } finally {
    loading.value = false
  }
}

const fetchDetail = async (id) => {
  loading.value = true
  try {
    const res = await axios.get(`${API_BASE}/detail/${id}`)
    if (res.data.code === 200) {
      detailData.value = res.data.data
      viewMode.value = 'detail'
      window.scrollTo(0, 0)
    } else {
      ElMessage.error(res.data.message || '获取详情失败')
    }
  } catch (error) {
    ElMessage.error('请求详情失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  queryParams.value.pageNum = 1
  fetchList()
}

const handleGoDetail = (id) => {
  fetchDetail(id)
}

const handlePageChange = (pageNum) => {
  queryParams.value.pageNum = pageNum
  fetchList()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const handleBackToList = () => {
  viewMode.value = 'list'
  detailData.value = null
}

const formatDate = (dateStr) => {
  return dateStr ? dateStr.replace('T', ' ').substring(0, 16) : ''
}

onMounted(() => {
  fetchList()
})
</script>

<style scoped>
.emergency-container { max-width: 700px; margin: 0 auto; background-color: #f0f3f7; min-height: 100vh; font-family: "PingFang SC", sans-serif; }
.gov-top-bar { height: 6px; width: 100%; }
.bg-blue { background: linear-gradient(90deg, #1b3a6d 0%, #2c5ba9 100%); }
.bg-red { background: linear-gradient(90deg, #d32f2f 0%, #ff5252 100%); }

/* 修改点：头部设为蓝底白字 */
.header {
  text-align: center;
  padding: 40px 20px;
  background: #1b3a6d; /* 政务蓝背景 */
  color: #ffffff;      /* 白色文字 */
  box-shadow: 0 2px 10px rgba(0,0,0,0.1);
}
.title-wrapper { display: flex; align-items: center; justify-content: center; gap: 10px; }
.title-icon { font-size: 28px; color: #ffffff; } /* 图标设为白色 */
.header h1 { font-size: 1.8rem; color: #ffffff; margin: 0; font-weight: 700; letter-spacing: 1px; }
.subtitle { font-size: 0.9rem; color: rgba(255, 255, 255, 0.85); margin-top: 10px; } /* 副标题设为浅白色 */

.search-section { padding: 15px 20px 5px; }
.custom-search :deep(.el-input-group__append) { background-color: #1b3a6d; color: #fff; border: none; }
.table-wrapper { margin: 15px 20px; background: #ffffff; padding: 5px; border-radius: 4px; box-shadow: 0 4px 16px rgba(0,0,0,0.08); border-top: 3px solid #1b3a6d; }
.notice-item { display: flex; align-items: center; padding: 18px 12px; border-bottom: 1px solid #f0f2f5; cursor: pointer; }
.notice-item:active { background-color: #f5f7fa; }
.item-left { flex: 1; }
.item-title-row { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.mini-tag { flex-shrink: 0; font-size: 10px; }
.notice-title { font-size: 1.05rem; color: #303133; font-weight: 500; }
.is-top-text { color: #d32f2f; font-weight: 600; }
.item-meta { display: flex; gap: 15px; font-size: 0.8rem; color: #909399; }
.arrow-icon { color: #c0c4cc; }
.detail-card { margin: 20px; background: #fff; padding: 30px 20px; border-radius: 4px; border-top: 3px solid #d32f2f; }
.detail-title { font-size: 1.4rem; color: #1b3a6d; text-align: center; margin-bottom: 20px; font-weight: 700; }
.detail-info-bar { background: #f8f9fc; padding: 12px; display: flex; justify-content: center; gap: 15px; border-radius: 4px; margin-bottom: 25px; font-size: 0.85rem; }
.detail-content { font-size: 1.05rem; line-height: 1.8; color: #333; min-height: 200px; }
.detail-content :deep(img) { max-width: 100%; }
.pagination-wrapper { display: flex; justify-content: center; padding: 4px 20px 12px; }
.action-bar { display: flex; justify-content: center; margin-top: 28px; }
.footer { text-align: center; margin-top: 30px; padding-bottom: 30px; }
.divider { height: 1px; background: #dcdfe6; width: 60%; margin: 0 auto 15px; }
.copyright { color: #909399; font-size: 0.75rem; }
</style>
