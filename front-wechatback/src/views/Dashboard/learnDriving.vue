<template>
  <div class="app-container">
    <el-card shadow="never">
      <!-- 搜索栏 -->
      <div class="header-tools">
        <div class="search-form">
          <el-input
            v-model="queryParams.name"
            placeholder="驾校名称"
            clearable
            class="filter-item"
            @keyup.enter="handleQuery"
          />
          <el-button type="primary" @click="handleQuery">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </div>
        <el-button type="success" @click="handleAdd">新增驾校</el-button>
      </div>

      <!-- 数据表格 -->
      <el-table v-loading="loading" :data="list" border stripe style="margin-top: 20px">
        <el-table-column label="名称" prop="name" min-width="160" show-overflow-tooltip />
        <el-table-column label="镇/街道" prop="town" width="100" align="center" />
        <el-table-column label="评分" width="70" align="center">
          <template #default="s"><span>{{ (s.row.rating||0).toFixed(1) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="70" align="center">
          <template #default="s">
            <el-tag :type="s.row.status===1?'success':'danger'" size="small">{{ s.row.status===1?'上架':'下架' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="105" align="center">
          <template #default="s"><span>{{ (s.row.createdAt||'').substring(0,10) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="200" fixed="right">
          <template #default="s">
            <el-button link type="primary" @click="handleUpdate(s.row)">编辑</el-button>
            <el-button link :type="s.row.status===1?'danger':'success'" @click="toggleStatus(s.row)">
              {{ s.row.status===1?'下架':'上架' }}
            </el-button>
            <el-button link type="danger" @click="handleDelete(s.row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="getList"
          @current-change="getList"
        />
      </div>
    </el-card>

    <!-- 新增/编辑弹窗 -->
    <el-dialog :title="dialog.title" v-model="dialog.visible" width="800px" destroy-on-close top="3vh">
      <!-- 腾讯地图搜索（仅新增时显示） -->
      <div v-if="!editId" style="margin-bottom:18px;padding:12px;background:#f8f9fb;border-radius:8px;">
        <div style="font-weight:600;margin-bottom:8px;font-size:13px;">从腾讯地图搜索驾校</div>
        <div style="display:flex;gap:8px;align-items:center;">
          <el-input v-model="searchKeyword" placeholder="搜索关键词（如：驾校）" clearable style="width:240px;" size="small" @keyup.enter="doSearch" />
          <el-button type="primary" size="small" @click="doSearch">搜索地图</el-button>
          <el-button v-if="false" type="success" size="small" @click="doImport" :loading="importing">批量导入</el-button>
        </div>
        <div v-if="searchResults.length" style="margin-top:8px;max-height:220px;overflow-y:auto;border:1px solid #e0e0e0;border-radius:6px;">
          <div v-for="r in searchResults" :key="r.poiId" style="padding:8px 12px;border-bottom:1px solid #f0f0f0;display:flex;justify-content:space-between;align-items:center;cursor:pointer;font-size:13px;" @click="fillForm(r)">
            <div style="flex:1;min-width:0;">
              <div style="font-weight:600;">{{ r.name }}</div>
              <div style="color:#888;margin-top:2px;">{{ r.address }}</div>
            </div>
            <el-button size="small" type="primary" style="margin-left:8px;">选择填充</el-button>
          </div>
        </div>
      </div>

      <!-- 表单 -->
      <el-form :model="form" label-width="90px" :rules="rules" ref="formRef">
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="驾校名称" prop="name"><el-input v-model="form.name" placeholder="请输入驾校名称" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系电话" prop="phone"><el-input v-model="form.phone" placeholder="联系电话" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="镇/街道" prop="town"><el-select v-model="form.town" placeholder="请选择" clearable style="width:100%;">
              <el-option v-for="t in towns" :key="t" :label="t" :value="t" /></el-select></el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="评分"><el-input-number v-model="form.rating" :min="0" :max="5" :step="0.1" :precision="1" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="详细地址" prop="addressDetail"><el-input v-model="form.addressDetail" placeholder="详细地址" /></el-form-item>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="经度" prop="longitude"><el-input v-model="form.longitude" placeholder="自动填充" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="纬度" prop="latitude"><el-input v-model="form.latitude" placeholder="自动填充" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="驾照类型" prop="licenseTypes">
          <el-checkbox-group v-model="form.licenseTypes">
            <el-checkbox v-for="lt in ALL_LICENSES" :key="lt" :label="lt" :value="lt" style="margin-right:8px;">{{ lt }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="简介" prop="description"><el-input v-model="form.description" type="textarea" :rows="5" placeholder="驾校介绍" /></el-form-item>

        <!-- 图片上传 -->
        <el-form-item label="驾校图片">
          <div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:8px;">
            <div v-for="(url, idx) in formImages" :key="url" draggable="true"
                 @dragstart="handleImageDragStart($event, idx)" @dragover="handleImageDragOver($event, idx)"
                 @drop="handleImageDrop($event, idx)" @dragend="resetImageDrag" :style="imageDragStyle(idx)"
                 style="position:relative;width:100px;height:100px;border-radius:8px;overflow:hidden;border:2px solid #e0e0e0;cursor:grab;transition:opacity .15s,transform .15s,border-color .15s,box-shadow .15s;">
              <img :src="url" draggable="false" style="width:100%;height:100%;object-fit:cover;" />
              <span v-if="idx===0" style="position:absolute;top:2px;left:2px;background:#1677ff;color:#fff;font-size:10px;padding:1px 6px;border-radius:4px;">封面</span>
              <span @click.stop="removeImage(idx)" style="position:absolute;top:2px;right:2px;background:rgba(0,0,0,0.5);color:#fff;border-radius:50%;cursor:pointer;width:20px;height:20px;display:flex;align-items:center;justify-content:center;font-size:14px;">×</span>
            </div>
            <input type="file" ref="fileInput" multiple accept="image/*" @change="handleFileChange" style="display:none" />
            <div v-if="formImages.length < 5" @click="$refs.fileInput.click()" style="width:100px;height:100px;border:2px dashed #d9d9d9;border-radius:8px;display:flex;align-items:center;justify-content:center;cursor:pointer;color:#999;flex-shrink:0;">
              <el-icon style="font-size:24px;"><Plus /></el-icon>
            </div>
          </div>
          <span style="font-size:11px;color:#888;">最多上传5张照片，可拖动图片互换位置，第一张自动设为封面。建议图片宽度不超过800px，大小200KB以内。点 × 删除。</span>
        </el-form-item>

        <!-- 地图图片预览 -->
        <el-form-item label="地图图片" v-if="tencentPhotos.length">
          <div style="display:flex;flex-wrap:wrap;gap:6px;">
            <div v-for="(url, idx) in tencentPhotos" :key="'tp'+idx" @click="adoptTencentPhoto(url)"
                 style="width:80px;height:80px;border-radius:6px;overflow:hidden;cursor:pointer;border:2px solid #e0e0e0;position:relative;"
                 title="点击添加到驾校图片">
              <img :src="url" style="width:100%;height:100%;object-fit:cover;" />
              <span style="position:absolute;bottom:0;left:0;right:0;background:rgba(0,0,0,0.4);color:#fff;font-size:10px;text-align:center;">添加</span>
            </div>
          </div>
          <span style="font-size:11px;color:#1677ff;">点击照片可将其添加到上方驾校图片中</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取 消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitLoading">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import axios from 'axios'
import { parseStoredImages, useMinioImages } from '@/composables/useMinioImages.js'

const API = '/api/v1/schools'
const ALL_LICENSES = ['A1','A2','A3','B1','B2','C1','C2','C3','C4','C5','C6','D','E','F','M','N','P']
const towns = ['娄东街道','陆渡街道','城厢镇','沙溪镇','浏河镇','浮桥镇','璜泾镇','双凤镇']

const getHeaders = () => ({
  'Authorization': 'Bearer ' + localStorage.getItem('token')
})

function parseLicenseField(val, fallback = []) {
  if (!val) return [...fallback]
  if (Array.isArray(val)) return val
  if (typeof val === 'string') {
    try {
      const arr = JSON.parse(val)
      if (Array.isArray(arr)) return arr
    } catch {
      const values = val.split(',')
        .map(item => item.trim().toUpperCase())
        .filter(item => ALL_LICENSES.includes(item))
      if (values.length) return [...new Set(values)]
    }
  }
  return [...fallback]
}

const loading = ref(false)
const submitLoading = ref(false)
const list = ref([])
const total = ref(0)
const formRef = ref(null)
const {
  fileInput,
  formImages,
  handleImageDragStart,
  handleImageDragOver,
  handleImageDrop,
  resetImageDrag,
  imageDragStyle,
  handleFileChange,
  removeImage,
  setImages
} = useMinioImages('驾校')

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  name: ''
})

const dialog = reactive({
  title: '',
  visible: false
})

const editId = ref(null)
const form = ref({
  name:'', phone:'', town:'', addressDetail:'', longitude:'', latitude:'',
  rating:4.5, description:'', licenseTypes:['C1','C2'], source:'manual', poiId:''
})

const rules = {
  name: [{ required: true, message: '驾校名称不能为空', trigger: 'blur' }],
  phone: [{ required: true, message: '电话不能为空', trigger: 'blur' }],
  town: [{ required: true, message: '镇/街道不能为空', trigger: 'change' }],
  addressDetail: [
    { required: true, message: '地址不能为空', trigger: 'blur' },
    { max: 100, message: '地址不能超过100字', trigger: 'blur' }
  ],
  longitude: [{ required: true, message: '经度不能为空', trigger: 'blur' }],
  latitude: [{ required: true, message: '纬度不能为空', trigger: 'blur' }],
  licenseTypes: [{ type: 'array', required: true, message: '请选择驾照类型', trigger: 'change' }],
  description: [{ max: 300, message: '简介不能超过300字', trigger: 'blur' }]
}

const tencentPhotos = ref([])
const searchKeyword = ref('驾校')
const searchResults = ref([])
const importing = ref(false)

// ==================== 列表 ====================

const getList = async () => {
  loading.value = true
  try {
    const { data: res } = await axios.get(API + '/list', {
      params: {
        pageNum: queryParams.pageNum,
        pageSize: queryParams.pageSize,
        name: queryParams.name || undefined
      },
      headers: getHeaders()
    })
    if (res.code === 200) {
      list.value = res.data || []
      total.value = res.paging?.total || 0
    }
  } catch (e) {
    ElMessage.error('数据加载失败')
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.pageNum = 1
  getList()
}

const resetQuery = () => {
  queryParams.name = ''
  handleQuery()
}

// ==================== 新增 / 编辑 ====================

const handleAdd = () => {
  editId.value = null
  form.value = {
    name:'', phone:'', town:'', addressDetail:'', longitude:'', latitude:'',
    rating:4.5, description:'', licenseTypes:['C1','C2'], source:'manual', poiId:''
  }
  setImages([])
  tencentPhotos.value = []
  searchResults.value = []
  searchKeyword.value = '驾校'
  dialog.title = '新增驾校'
  dialog.visible = true
}

const handleUpdate = async (row) => {
  editId.value = row.id
  setImages([])
  try {
    const { data: detailRes } = await axios.get(`${API}/${row.id}`, { headers: getHeaders() })
    if (detailRes.code !== 200 || !detailRes.data) {
      throw new Error(detailRes.message || '驾校详情数据不完整')
    }
    const school = detailRes.data
    form.value = {
      name: school.name || '',
      phone: school.phone || '',
      town: school.town || '',
      addressDetail: school.addressDetail || '',
      longitude: school.longitude != null ? school.longitude.toString() : '',
      latitude: school.latitude != null ? school.latitude.toString() : '',
      rating: school.rating != null ? Number(school.rating) : 4.5,
      description: school.description || '',
      licenseTypes: parseLicenseField(school.licenseTypes),
      source: school.source || 'manual',
      poiId: school.poiId || ''
    }
    setImages(parseStoredImages(school))
  } catch (error) {
    editId.value = null
    ElMessage.error(error.response?.data?.message || error.message || '驾校详情加载失败，请稍后重试')
    return
  }
  tencentPhotos.value = []
  searchResults.value = []
  dialog.title = '编辑驾校'
  dialog.visible = true
}

// ==================== 腾讯地图搜索 ====================

async function doSearch() {
  try {
    const { data: res } = await axios.post(API + '/tencent/search', { keyword: searchKeyword.value || '驾校' }, { headers: getHeaders() })
    if (res.code === 200 && res.data?.success) searchResults.value = res.data.results || []
    else ElMessage.error(res.data?.message || '搜索失败')
  } catch (e) { ElMessage.error('搜索失败') }
}

async function doImport() {
  importing.value = true
  try {
    const { data: res } = await axios.post(API + '/tencent/import', {
      keyword: searchKeyword.value || '驾校',
      licenseTypes: [...form.value.licenseTypes]
    }, { headers: getHeaders() })
    if (res.code === 200 && res.data?.success) { ElMessage.success(res.data.message); getList() }
    else ElMessage.error(res.data?.message || '导入失败')
  } catch (e) { ElMessage.error('导入失败') } finally { importing.value = false }
}

function fillForm(r) {
  form.value.name = r.name || ''
  form.value.addressDetail = r.address || ''
  form.value.longitude = r.longitude?.toString() || ''
  form.value.latitude = r.latitude?.toString() || ''
  form.value.source = 'tencent_map'
  form.value.poiId = r.poiId || ''
  if (r.phone) form.value.phone = r.phone
  setImages([])
  tencentPhotos.value = []

  for (const t of towns) {
    if (r.address && r.address.includes(t)) { form.value.town = t; break }
  }
  // 如果完整名称未匹配，尝试用去掉后缀的名称匹配（如"沙溪"匹配"沙溪镇"）
  if (!form.value.town && r.address) {
    for (const t of towns) {
      const short = t.replace('镇','').replace('街道','')
      if (short.length >= 2 && r.address.includes(short)) { form.value.town = t; break }
    }
  }

  if (r.poiId) {
    axios.post(API + '/tencent/poi-photos', { poiId: r.poiId }, { headers: getHeaders() }).then(({ data: res }) => {
      if (res.code === 200 && res.data?.success) tencentPhotos.value = res.data.photos || []
    }).catch(() => {})
  }

  searchResults.value = []
  ElMessage.success('已填充：' + r.name + '，请补充信息后提交')
}

function adoptTencentPhoto(url) {
  if (!formImages.value.includes(url)) {
    formImages.value.push(url)
    ElMessage.success('已添加到驾校图片')
  }
}

// ==================== 图片上传 ====================

// ==================== 提交 ====================

const submitForm = async () => {
  formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        const payload = {
          name: form.value.name,
          town: form.value.town,
          addressDetail: form.value.addressDetail,
          longitude: form.value.longitude,
          latitude: form.value.latitude,
          rating: form.value.rating,
          phone: form.value.phone,
          description: form.value.description,
          source: form.value.source,
          poiId: form.value.poiId,
          licenseTypes: form.value.licenseTypes
        }
        if (editId.value) payload.id = editId.value
        payload.imageUrls = [...formImages.value]
        payload.coverImage = formImages.value[0] || ''
        const { data: res } = await axios.post(API, payload, { headers: getHeaders() })
        if (res.code === 200 && res.data?.success) {
          ElMessage.success(res.data.message)
          dialog.visible = false
          getList()
        } else {
          ElMessage.error(res.data?.message || '保存失败')
        }
      } catch (e) {
        const msg = e.response?.data?.data?.message || e.response?.data?.message || e.message || '网络错误'
        ElMessage.error(msg)
      } finally {
        submitLoading.value = false
      }
    }
  })
}

// ==================== 上下架 / 删除 ====================

async function toggleStatus(row) {
  const ns = row.status === 1 ? 0 : 1
  try {
    await axios.put(API + '/' + row.id + '/status', { status: ns }, { headers: getHeaders() })
    ElMessage.success(ns === 1 ? '已上架' : '已下架')
    getList()
  } catch (e) { ElMessage.error('操作失败') }
}

const handleDelete = (id) => {
  ElMessageBox.confirm('确定删除该驾校吗？', '提示', { type: 'warning', cancelButtonText: '取消', confirmButtonText: '是' }).then(async () => {
    const { data: res } = await axios.delete(`${API}/${id}`, { headers: getHeaders() })
    if (res.code === 200) {
      ElMessage.success('删除成功')
      getList()
    }
  })
}

onMounted(() => getList())
</script>

<style scoped>
.app-container {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: 100vh;
}
.header-tools {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.filter-item {
  width: 180px;
  margin-right: 10px;
}
.search-form {
  display: flex;
  align-items: center;
}
.pagination {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
