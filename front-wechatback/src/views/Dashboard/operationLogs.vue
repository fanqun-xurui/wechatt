<template>
  <div class="page">
    <div class="page-header">
      <h2>操作日志</h2><p>记录后台人员成功执行的新增、编辑、删除、置顶、下架等操作，数据保留 3 个月。</p>
    </div>
    <div class="toolbar">
      <el-date-picker v-model="dateRange" type="datetimerange" value-format="YYYY-MM-DDTHH:mm:ss" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间" @change="search" />
      <el-input v-model="keyword" clearable placeholder="账号、姓名、操作或页面" class="search-input" @keyup.enter="search" @clear="search"><template #append><el-button @click="search"><el-icon><Search /></el-icon></el-button></template></el-input>
    </div>
    <el-table v-loading="loading" :data="records" border stripe>
      <el-table-column prop="userName" label="账号" min-width="130" show-overflow-tooltip />
      <el-table-column prop="realName" label="姓名" min-width="110" show-overflow-tooltip><template #default="{ row }">{{ row.realName || '-' }}</template></el-table-column>
      <el-table-column prop="action" label="操作" min-width="120" align="center"><template #default="{ row }"><el-tag type="primary" effect="plain">{{ row.action }}</el-tag></template></el-table-column>
      <el-table-column prop="moduleName" label="页面功能" min-width="190" show-overflow-tooltip />
      <el-table-column prop="operationTime" label="操作时间" min-width="180" align="center"><template #default="{ row }">{{ formatTime(row.operationTime) }}</template></el-table-column>
    </el-table>
    <div class="pagination"><el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" :page-sizes="[20, 50, 100]" layout="total, sizes, prev, pager, next" @current-change="fetchRecords" @size-change="handleSizeChange" /></div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import service from '@/utils/request.js'

const records = ref([]); const total = ref(0); const loading = ref(false); const keyword = ref(''); const dateRange = ref([]); const query = reactive({ pageNum: 1, pageSize: 20 })
async function fetchRecords() {
  loading.value = true
  try {
    const response = await service.get('/v1/system/operation-logs', { params: { ...query, keyword: keyword.value || undefined, startTime: dateRange.value?.[0], endTime: dateRange.value?.[1] }, showLoading: false })
    records.value = response.data || []; total.value = response.paging?.total || 0
  } finally { loading.value = false }
}
function search() { query.pageNum = 1; fetchRecords() }
function handleSizeChange() { query.pageNum = 1; fetchRecords() }
function formatTime(value) { return value ? String(value).replace('T', ' ').substring(0, 19) : '-' }
onMounted(fetchRecords)
</script>

<style scoped>
.page { min-height: 100%; padding: 24px; box-sizing: border-box; background: #fff; }.page-header { margin-bottom: 18px; }.page-header h2 { margin: 0 0 6px; }.page-header p { margin: 0; color: #909399; }.toolbar { display: grid; grid-template-columns: minmax(300px, 2fr) minmax(300px, 1fr); gap: 12px; max-width: 900px; margin-bottom: 18px; }.search-input { width: 100%; }.pagination { display: flex; justify-content: flex-end; margin-top: 20px; } @media (max-width: 760px) { .toolbar { display: flex; flex-direction: column; }.search-input { width: 100%; } }
</style>
