<template>
  <div class="app-container">
    <el-card shadow="never">
      <!-- 组合过滤搜索栏 -->
      <div class="header-tools">
        <div class="search-form">
          <el-input
            v-model="queryParams.name"
            placeholder="物品名称"
            clearable
            class="filter-item"
            @keyup.enter="handleQuery"
          />
          <el-input
            v-model="queryParams.location"
            placeholder="拾取地点"
            clearable
            class="filter-item"
            @keyup.enter="handleQuery"
          />
          <el-select
            v-model="queryParams.status"
            placeholder="认领状态"
            clearable
            class="filter-item"
            style="width: 130px"
          >
            <el-option label="待认领" value="待认领" />
            <el-option label="已认领" value="已认领" />
          </el-select>
          <el-button type="primary" @click="handleQuery">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </div>
        <el-button type="success" @click="handleAdd">发布公示</el-button>
      </div>

      <!-- 数据表格 -->
      <el-table v-loading="loading" :data="list" border stripe style="margin-top: 20px">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column label="物品图片" width="120" align="center">
          <template #default="scope">
            <el-image
              v-if="scope.row.photo"
              style="width: 80px; height: 60px; border-radius: 4px; background: #f5f7fa"
              :src="scope.row.photo"
              fit="cover"
            >
              <template #error><div class="image-slot">无图</div></template>
            </el-image>
            <div v-else class="image-slot">无图</div>
          </template>
        </el-table-column>
        <el-table-column label="物品名称" prop="name" align="center" />
        <el-table-column label="拾取地点" prop="location" align="center" show-overflow-tooltip />
        <el-table-column label="拾取时间" prop="time" align="center" width="160">
          <template #default="scope">
            {{ scope.row.time ? scope.row.time.replace('T',' ').substring(0, 16) : '-' }}
          </template>
        </el-table-column>
        <el-table-column label="状态" prop="status" align="center" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.status === '已认领' ? 'info' : 'warning'" effect="dark">
              {{ scope.row.status || '待认领' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" prop="createdAt" align="center" width="170" />

        <el-table-column label="操作" align="center" width="220">
          <template #default="scope">
            <el-button link type="primary" @click="handleUpdate(scope.row)">编辑</el-button>
            <el-button link :type="scope.row.status==='待认领'?'success':'warning'" @click="toggleStatus(scope.row)">
              {{ scope.row.status==='待认领'?'标记认领':'取消认领' }}
            </el-button>
            <el-button link type="danger" @click="handleDelete(scope.row.id)">删除</el-button>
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

    <!-- 弹窗 -->
    <el-dialog :title="dialog.title" v-model="dialog.visible" width="500px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="物品名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入物品名称" />
        </el-form-item>
        <el-form-item label="拾取时间" prop="time">
          <el-date-picker
            v-model="form.time"
            type="datetime"
            format="YYYY-MM-DD HH:mm"
            placeholder="选择拾取时间"
            style="width: 100%"
            :disabled-date="disabledDate"
          />
        </el-form-item>
        <el-form-item label="拾取地点" prop="location">
          <el-input v-model="form.location" placeholder="请输入详细地点" />
        </el-form-item>
        <el-form-item label="物品照片">
          <div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:8px;">
            <div v-for="(url, idx) in formImages" :key="url" draggable="true"
                 @dragstart="handleImageDragStart($event, idx)" @dragover="handleImageDragOver($event, idx)"
                 @drop="handleImageDrop($event, idx)" @dragend="resetImageDrag" :style="imageDragStyle(idx)"
                 style="position:relative;width:100px;height:100px;border-radius:8px;overflow:hidden;border:2px solid #e0e0e0;cursor:grab;transition:opacity .15s,transform .15s,border-color .15s,box-shadow .15s;">
              <img :src="url" alt="图片" draggable="false" style="width:100%;height:100%;object-fit:cover;" />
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
        <el-form-item label="认领状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio label="待认领">待认领</el-radio>
            <el-radio label="已认领">已认领</el-radio>
          </el-radio-group>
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

const API_BASE = '/api/v1/foundNotice'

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
} = useMinioImages('失物招领')

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  name: '',
  location: '',
  status: ''
})

const dialog = reactive({
  title: '',
  visible: false
})

const form = ref({
  id: undefined,
  name: '',
  time: '',
  location: '',
  photo: '',
  status: '待认领'
})

const rules = {
  name: [{ required: true, message: '名称不能为空', trigger: 'blur' }],
  time: [{ required: true, message: '时间不能为空', trigger: 'change' }],
  location: [{ required: true, message: '地点不能为空', trigger: 'blur' }]
}

// 发布时间不能超过今天
const disabledDate = (date) => {
  const today = new Date()
  today.setHours(23, 59, 59, 999)
  return date.getTime() > today.getTime()
}

// 列表查询
const getList = async () => {
  loading.value = true
  try {
    const { data: res } = await axios.get(`${API_BASE}/list`, {
      params: queryParams,
      headers: { 'Authorization': 'Bearer ' + localStorage.getItem('token') }
    })
    if (res.code === 200) {
      list.value = res.data
      total.value = res.paging ? res.paging.total : 0
    }
  } catch {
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
  queryParams.location = ''
  queryParams.status = ''
  handleQuery()
}

// 增删改
const handleAdd = () => {
  form.value = {
    id: undefined,
    name: '',
    time: '',
    location: '',
    photo: '',
    status: '待认领'
  }
  setImages([])
  dialog.title = '发布失物招领'
  dialog.visible = true
}

const handleUpdate = async (row) => {
  setImages([])
  try {
    const { data: detailRes } = await axios.get(`${API_BASE}/${row.id}`, {
      headers: { 'Authorization': 'Bearer ' + localStorage.getItem('token') }
    })
    if (detailRes.code !== 200 || !detailRes.data) {
      throw new Error(detailRes.message || '失物招领详情数据不完整')
    }
    const detail = detailRes.data
    form.value = {
      ...detail,
      time: detail.time ? new Date(detail.time) : ''
    }
    setImages(parseStoredImages(detail))
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '失物招领详情加载失败，请稍后重试')
    return
  }
  dialog.title = '编辑公示'
  dialog.visible = true
}

// 格式化 Date → "yyyy-MM-dd HH:mm:ss"（本地时间）
function fmtTime(d) {
  if (!d || !(d instanceof Date)) return d || ''
  const pad = n => String(n).padStart(2, '0')
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + ' ' +
         pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds())
}

const submitForm = async () => {
  formRef.value.validate(async (valid) => {
    if (!valid) { ElMessage.warning('请完善表单信息'); return }
      submitLoading.value = true
      try {
        const isUpdate = !!form.value.id
        const url = isUpdate ? `${API_BASE}/update` : `${API_BASE}/add`
        const payload = { ...form.value, time: fmtTime(form.value.time) }
        payload.photo = formImages.value[0] || ''
        payload.imageUrls = [...formImages.value]
        payload.images = JSON.stringify(formImages.value)
        const { data: res } = await axios[isUpdate ? 'put' : 'post'](url, payload, {
          headers: { 'Authorization': 'Bearer ' + localStorage.getItem('token') }
        })
        if (res.code === 200) {
          ElMessage.success('保存成功')
          dialog.visible = false
          getList()
        } else {
          ElMessage.error(res.message || '保存失败')
        }
      } catch {
        ElMessage.error('网络请求异常')
      } finally {
        submitLoading.value = false
      }
  })
}

const handleDelete = (id) => {
  ElMessageBox.confirm('确定删除该记录吗？', '提示', { type: 'warning', cancelButtonText: '取消', confirmButtonText: '是' }).then(async () => {
    const { data: res } = await axios.delete(`${API_BASE}/${id}`, {
      headers: { 'Authorization': 'Bearer ' + localStorage.getItem('token') }
    })
    if (res.code === 200) {
      ElMessage.success('删除成功')
      getList()
    }
  })
}

const toggleStatus = async (row) => {
  const newStatus = row.status === '待认领' ? '已认领' : '待认领'
  try {
    const { data: res } = await axios.put(`${API_BASE}/${row.id}/status`, { status: newStatus }, {
      headers: { 'Authorization': 'Bearer ' + localStorage.getItem('token') }
    })
    if (res.code === 200) {
      ElMessage.success(newStatus === '已认领' ? '已标记为认领' : '已取消认领')
      getList()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch { ElMessage.error('操作失败') }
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
  justify-content:space-between;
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
.image-slot {
  font-size: 12px;
  color: #909399;
  width: 80px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  border-radius: 4px;
}
</style>
