<template>
  <div class="app-container">
    <el-card shadow="never">
      <!-- 搜索栏 -->
      <div class="header-tools">
        <div class="search-form">
          <el-input
            v-model="queryParams.name"
            placeholder="快递公司名称"
            clearable
            class="filter-item"
            @keyup.enter="handleQuery"
          />
          <el-button type="primary" @click="handleQuery">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </div>
        <el-button type="success" @click="handleAdd">新增快递店</el-button>
      </div>

      <!-- 数据表格 -->
      <el-table v-loading="loading" :data="list" border stripe style="margin-top: 20px">
        <el-table-column label="排序" prop="sort" width="70" align="center" />
        <el-table-column label="Logo" width="100" align="center">
          <template #default="scope">
            <el-image
              style="width: 50px; height: 50px; border-radius: 4px"
              :src="getLogoUrl(scope.row.logo)"
              :preview-src-list="[getLogoUrl(scope.row.logo)]"
              preview-teleported
              fit="cover"
            >
              <template #error>
                <div class="image-slot">无图</div>
              </template>
            </el-image>
          </template>
        </el-table-column>
        <el-table-column label="快递公司名称" prop="name" align="center" min-width="120" />
        <el-table-column label="跳转链接" prop="url" align="center" show-overflow-tooltip>
          <template #default="scope">
            <el-link type="primary" :href="scope.row.url" target="_blank">{{ scope.row.url }}</el-link>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" prop="updatedAt" align="center" width="170" />

        <el-table-column label="操作" align="center" width="260" fixed="right">
          <template #default="scope">
            <el-button link type="warning" @click="handleMove(scope.row.id, 'up')">上移</el-button>
            <el-button link type="warning" @click="handleMove(scope.row.id, 'down')">下移</el-button>
            <el-button link type="primary" @click="handleUpdate(scope.row)">编辑</el-button>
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
        <el-form-item label="公司名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入快递公司名称" />
        </el-form-item>

        <el-form-item label="Logo" prop="logo">
          <el-upload
            class="logo-uploader"
            action="/api/v1/files/upload"
            :headers="headers"
            :show-file-list="false"
            :on-success="handleUploadSuccess"
            name="file"
          >
            <img v-if="form.logo" :src="getLogoUrl(form.logo)" class="logo-preview" />
            <el-icon v-else class="uploader-icon"><Plus /></el-icon>
          </el-upload>
          <div class="upload-tip">建议尺寸 200x200, 支持 jpg/png</div>
        </el-form-item>

        <el-form-item label="跳转链接" prop="url">
          <el-input v-model="form.url" placeholder="请输入官网或小程序路径" />
        </el-form-item>

        <el-form-item label="排序权重" prop="sort">
          <el-input-number v-model="form.sort" :min="0" />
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

const API_BASE = '/api/v1/sendCourier'

// 获取 Token
const headers = reactive({
  'Authorization': 'Bearer ' + localStorage.getItem('token')
})

const loading = ref(false)
const submitLoading = ref(false)
const list = ref([])
const total = ref(0)
const formRef = ref(null)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  name: ''
})

const dialog = reactive({
  title: '',
  visible: false
})

const form = ref({
  id: undefined,
  name: '',
  logo: '',
  url: '',
  sort: 0
})

const rules = {
  name: [{ required: true, message: '公司名称不能为空', trigger: 'blur' }],
  logo: [{ required: true, message: '请上传公司Logo', trigger: 'change' }],
  url: [{ required: true, message: '链接地址不能为空', trigger: 'blur' }]
}

// 兼容新旧 MinIO URL 格式：完整 URL 直接使用，裸路径拼接 MinIO 地址
const MINIO_BASE = 'http://127.0.0.1:9000/we-images/'
const getLogoUrl = (logo) => {
  if (!logo) return ''
  if (logo.startsWith('http')) return logo
  return MINIO_BASE + logo
}
const getList = async () => {
  loading.value = true
  try {
    const { data: res } = await axios.get(`${API_BASE}/list`, {
      params: queryParams,
      headers: headers
    })
    if (res.code === 200) {
      list.value = res.data
      total.value = res.paging ? res.paging.total : 0
    }
  } catch (e) {
    ElMessage.error('加载失败')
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

// 2. 上传成功回调
const handleUploadSuccess = (res) => {
  const url = res?.data?.url || res?.url || res?.fileUrl
  if (url) {
    form.value.logo = url
    ElMessage.success('Logo上传成功')
  } else {
    ElMessage.error('上传失败：' + (res?.data?.message || res?.message || '未知错误'))
  }
}

// 3. 增删改
const handleAdd = () => {
  form.value = {
    id: undefined,
    name: '',
    logo: '',
    url: '',
    sort: list.value.length > 0 ? Math.max(...list.value.map(i => i.sort)) + 1 : 1
  }
  dialog.title = '新增快递公司'
  dialog.visible = true
}

const handleUpdate = (row) => {
  form.value = { ...row }
  dialog.title = '编辑快递公司'
  dialog.visible = true
}

const submitForm = async () => {
  formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        const isUpdate = !!form.value.id
        const { data: res } = await axios({
          method: isUpdate ? 'put' : 'post',
          url: API_BASE,
          data: form.value,
          headers: headers
        })
        if (res.code === 200) {
          ElMessage.success('保存成功')
          dialog.visible = false
          getList()
        }
      } finally {
        submitLoading.value = false
      }
    }
  })
}

const handleDelete = (id) => {
  ElMessageBox.confirm('确定删除该快递公司吗？', '警告', { type: 'warning', cancelButtonText: '取消', confirmButtonText: '是' }).then(async () => {
    const { data: res } = await axios.delete(`${API_BASE}/${id}`, {
      headers: headers
    })
    if (res.code === 200) {
      ElMessage.success('删除成功')
      getList()
    }
  })
}

// 4. 排序移动
const handleMove = async (id, type) => {
  try {
    const { data: res } = await axios.post(`${API_BASE}/move`, null, {
      params: { id, type },
      headers: headers
    })
    if (res.code === 200) {
      getList()
    }
  } catch (e) {
    ElMessage.error('操作失败')
  }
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
  width: 200px;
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
/* 上传样式 */
.logo-uploader {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  width: 100px;
  height: 100px;
  display: flex;
  justify-content: center;
  align-items: center;
  background: #fafafa;
}
.logo-uploader:hover {
  border-color: #409eff;
}
.logo-preview {
  width: 100px;
  height: 100px;
  object-fit: contain;
}
.uploader-icon {
  font-size: 28px;
  color: #8c939d;
}
.upload-tip {
  font-size: 12px;
  color: #999;
  margin-top: 5px;
}
.image-slot {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 100%;
  background: #f5f7fa;
  color: #909399;
  font-size: 12px;
}
</style>
