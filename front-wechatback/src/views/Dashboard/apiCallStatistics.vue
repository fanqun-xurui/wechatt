<template>
  <div class="page">
    <div class="page-header">
      <div>
        <h2>接口调用量</h2>
        <p>统计所有无需登录的公共接口调用量，数据保留 12 个月。</p>
      </div>
    </div>

    <div class="summary-grid" v-loading="summaryLoading">
      <div class="summary-card"><span>今日调用量</span><strong>{{ summary.today }}</strong></div>
      <div class="summary-card"><span>本月调用量</span><strong>{{ summary.thisMonth }}</strong></div>
      <div class="summary-card"><span>近 12 个月调用量</span><strong>{{ summary.lastTwelveMonths }}</strong></div>
    </div>

    <div class="toolbar">
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        @change="search"
      />
      <el-input v-model="keyword" clearable placeholder="按接口中文名称搜索" class="search-input" @keyup.enter="search" @clear="search">
        <template #append><el-button @click="search"><el-icon><Search /></el-icon></el-button></template>
      </el-input>
    </div>

    <el-table v-loading="loading" :data="records" border stripe>
      <el-table-column prop="statisticDate" label="统计日期" width="130" align="center" />
      <el-table-column label="接口名称" min-width="210">
        <template #default="{ row }">
          <div class="api-name">{{ row.apiName || apiInfo(row.apiPath).name }}</div>
          <el-tooltip :content="row.apiPath" placement="top" :show-after="180">
            <div class="api-path">{{ row.apiPath }}</div>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column label="接口说明" min-width="280" show-overflow-tooltip>
        <template #default="{ row }">{{ row.apiDescription || apiInfo(row.apiPath).description }}</template>
      </el-table-column>
      <el-table-column prop="httpMethod" label="方法" width="100" align="center">
        <template #default="{ row }"><el-tag size="small" effect="plain">{{ row.httpMethod }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="callCount" label="调用量" width="130" align="right" />
      <el-table-column prop="updatedAt" label="最后计入时间" min-width="180" align="center">
        <template #default="{ row }">{{ formatTime(row.updatedAt) }}</template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" :page-sizes="[20, 50, 100]" layout="total, sizes, prev, pager, next" @current-change="fetchRecords" @size-change="handleSizeChange" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import service from '@/utils/request.js'

const records = ref([])
const total = ref(0)
const loading = ref(false)
const summaryLoading = ref(false)
const keyword = ref('')
const dateRange = ref([])
const query = reactive({ pageNum: 1, pageSize: 20 })
const summary = reactive({ today: 0, thisMonth: 0, lastTwelveMonths: 0 })

const apiDefinitions = [
  { match: '/public/emergencyPhone/all', name: '应急电话查询', description: '向公众返回按排序展示的应急联系电话。' },
  { match: '/public/foundNotice/list', name: '失物招领公示', description: '分页查询待认领及近期已认领的失物信息。' },
  { match: '/public/learnDriving/list', name: '学车信息查询（旧版）', description: '返回旧版“我要学车”服务信息，供兼容页面使用。' },
  { match: '/public/schools/list', name: '驾校列表查询', description: '按区域、准驾车型筛选并展示已上架驾校。' },
  { match: '/public/schools/detail/', name: '驾校详情查询', description: '查询单个驾校的联系方式、介绍、图片与准驾车型。' },
  { match: '/public/schools/filters', name: '驾校筛选项查询', description: '返回驾校查询页面所需的区域和准驾车型筛选项。' },
  { match: '/public/repairCar/list', name: '修车店列表查询', description: '查询已上架修车店及其基本服务信息。' },
  { match: '/public/repairCar/detail/', name: '修车店详情查询', description: '查询单个修车店的地址、联系方式、介绍和图片。' },
  { match: '/public/repairCar/filters', name: '修车店筛选项查询', description: '返回修车店查询页面所需的区域筛选项。' },
  { match: '/public/rentCar/list', name: '租车店列表查询', description: '查询已上架租车店及其基本服务信息。' },
  { match: '/public/rentCar/detail/', name: '租车店详情查询', description: '查询单个租车店的地址、联系方式、介绍和图片。' },
  { match: '/public/rentCar/filters', name: '租车店筛选项查询', description: '返回租车店查询页面所需的区域筛选项。' },
  { match: '/public/workNotice/list', name: '水运服务公告列表', description: '分页查询水运服务作业公告。' },
  { match: '/public/workNotice/detail/', name: '水运服务公告详情', description: '查询单条水运服务作业公告的正文内容。' },
  { match: '/public/station/taicangSouth', name: '太仓南站车位查询', description: '获取太仓南站停车场的实时车位数据。' },
  { match: '/public/station/taicang', name: '太仓站车位查询', description: '获取太仓站停车场的实时车位数据。' },
  { match: '/public/parking_space/occupancynum', name: '204国道服务区车位查询', description: '获取204国道服务区各车型与充电车位的实时占用数据。' },
  { match: '/public/integrations/bluecard/heartbeat', name: '太仓站车位心跳接收', description: '接收蓝卡云每30秒推送的太仓站车位数据；需签名校验。' }
]

async function fetchRecords() {
  loading.value = true
  try {
    const response = await service.get('/v1/system/api-calls', {
      params: { ...query, keyword: keyword.value || undefined, startDate: dateRange.value?.[0], endDate: dateRange.value?.[1] },
      showLoading: false
    })
    records.value = response.data || []
    total.value = response.paging?.total || 0
  } finally { loading.value = false }
}

async function fetchSummary() {
  summaryLoading.value = true
  try { Object.assign(summary, (await service.get('/v1/system/api-calls/summary', { showLoading: false })).data || {}) }
  finally { summaryLoading.value = false }
}

function search() { query.pageNum = 1; fetchRecords() }
function handleSizeChange() { query.pageNum = 1; fetchRecords() }
function formatTime(value) { return value ? String(value).replace('T', ' ').substring(0, 19) : '-' }
function apiInfo(path) {
  return apiDefinitions.find(item => path.includes(item.match)) || {
    name: '公共接口',
    description: '未配置中文说明的公共接口。'
  }
}
onMounted(() => { fetchSummary(); fetchRecords() })
</script>

<style scoped>
.page { min-height: 100%; padding: 24px; box-sizing: border-box; background: #fff; }
.page-header { margin-bottom: 18px; }.page-header h2 { margin: 0 0 6px; }.page-header p { margin: 0; color: #909399; }
.summary-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; margin-bottom: 20px; }
.summary-card { padding: 18px 20px; border: 1px solid #e8edf5; border-radius: 10px; background: linear-gradient(135deg, #f8fbff, #fff); }.summary-card span { color: #738096; font-size: 14px; }.summary-card strong { display: block; margin-top: 10px; color: #2468b5; font-size: 30px; line-height: 1; }
.toolbar { display: grid; grid-template-columns: minmax(300px, 2fr) minmax(300px, 1fr); gap: 12px; max-width: 900px; margin-bottom: 18px; }.search-input { width: 100%; }.api-name { color: #303133; font-weight: 600; }.api-path { max-width: 250px; margin-top: 4px; overflow: hidden; color: #909399; font-family: Consolas, monospace; font-size: 12px; text-overflow: ellipsis; white-space: nowrap; }.pagination { display: flex; justify-content: flex-end; margin-top: 20px; }
@media (max-width: 760px) { .summary-grid { grid-template-columns: 1fr; }.toolbar { display: flex; flex-direction: column; }.search-input { width: 100%; } }
</style>
