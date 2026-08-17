<template>
  <div class="app-container">
    <el-card shadow="never">
      <!-- 搜索和新增按钮 -->
      <div class="filter-container" style="margin-bottom: 20px; display: flex; justify-content: space-between;">
        <div class="left">
          <el-input
            v-model="queryParams.title"
            placeholder="搜索公告标题"
            style="width: 250px; margin-right: 10px;"
            clearable
            @clear="handleQuery"
            @keyup.enter="handleQuery"
          />
          <el-button type="primary" @click="handleQuery">查询</el-button>
        </div>
        <div>
          <el-button type="success" @click="handleAdd">新增公告</el-button>
        </div>
      </div>

      <!-- 表格 -->
      <el-table v-loading="loading" :data="list" border stripe style="width: 100%">
        <!-- 1. 新增序号列 (type="index" 配合 :index 方法实现翻页连续) -->
        <el-table-column
          label="序号"
          type="index"
          :index="indexMethod"
          width="70"
          align="center"
        />

        <el-table-column label="置顶" width="80" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.isTop === 1" type="warning" effect="dark">置顶</el-tag>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column label="标题" prop="title" align="center" show-overflow-tooltip />
        <el-table-column label="发布人" prop="name" align="center" width="120" />
        <el-table-column label="类型" align="center" width="100">
          <template #default="scope">
            <el-tag :type="scope.row.type === '1' ? 'danger' : 'info'">
              {{ scope.row.type === '1' ? '紧急' : '普通' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" prop="time" align="center" width="180" />
        <el-table-column label="操作" align="center" width="260">
          <template #default="scope">
            <div class="operation-buttons">
              <el-button link type="primary" @click="handleUpdate(scope.row)">编辑</el-button>
              <el-button link :type="scope.row.isTop===1?'warning':'success'" @click="toggleTop(scope.row)">
              {{ scope.row.isTop===1?'取消置顶':'置顶' }}
              </el-button>
              <el-button link type="danger" @click="handleDelete(scope.row.id)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container" style="margin-top: 20px; display: flex; justify-content: flex-end;">
        <el-pagination
          v-model:current-page="queryParams.pageNum"
          v-model:page-size="queryParams.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="getList"
          @current-change="getList"
        />
      </div>
    </el-card>

    <!-- 新增/编辑弹窗 -->
    <el-dialog :title="dialog.title" v-model="dialog.visible" width="900px" destroy-on-close top="4vh">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入公告标题" />
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="发布人" prop="name">
              <el-input v-model="form.name" placeholder="请输入发布人" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布时间" prop="time">
              <el-date-picker
                v-model="form.time"
                type="datetime"
                placeholder="选择时间"
                value-format="YYYY-MM-DD HH:mm:ss"
                style="width: 100%"
                :disabled-date="disabledDate"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="公告类别" prop="type">
              <el-radio-group v-model="form.type">
                <el-radio label="0">普通</el-radio>
                <el-radio label="1">紧急</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否置顶">
              <el-switch v-model="form.isTop" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="置顶权重" v-if="form.isTop === 1" prop="topSort">
          <el-input-number v-model="form.topSort" :min="0" />
          <span style="font-size: 12px; color: #909399; margin-left: 10px;">数字越大越靠前</span>
        </el-form-item>

        <el-form-item label="公告内容" prop="content">
          <RichTextEditor
            v-model="form.content"
            placeholder="请输入公告详细内容"
            @blur="formRef?.validateField('content')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'
import RichTextEditor from '@/components/RichTextEditor/index.vue'

// 配置
const API_BASE = '/api/v1/workNotice'

// 获取 Token 和请求头
const getHeaders = () => {
  const token = localStorage.getItem('token')
  return {
    'Authorization': 'Bearer ' + token,
    'Content-Type': 'application/json'
  }
}

const loading = ref(false)
const list = ref([])
const total = ref(0)
const formRef = ref(null)

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: ''
})

const dialog = reactive({
  title: '',
  visible: false
})

const form = ref({
  id: undefined,
  title: '',
  name: '',
  time: '',
  type: '0',
  content: '',
  isTop: 0,
  topSort: 0
})

const rules = {
  title: [{ required: true, message: '标题不能为空', trigger: 'blur' }],
  name: [{ required: true, message: '发布人不能为空', trigger: 'blur' }],
  time: [{ required: true, message: '发布时间不能为空', trigger: 'change' }],
  content: [{ required: true, message: '内容不能为空', trigger: 'blur' }]
}

// 发布时间不能超过今天
const disabledDate = (date) => {
  const today = new Date()
  today.setHours(23, 59, 59, 999)
  return date.getTime() > today.getTime()
}

// 序号计算方法：当前页起始序号 + 当前行索引 + 1
const indexMethod = (index) => {
  return (queryParams.pageNum - 1) * queryParams.pageSize + index + 1
}

// 1. 获取列表
const getList = async () => {
  loading.value = true
  try {
    const response = await axios.get(`${API_BASE}/list`, {
      headers: getHeaders(),
      params: queryParams
    })

    const res = response.data
    if (res.code === 200) {
      list.value = res.data
      total.value = res.paging.total
    } else {
      ElMessage.error(res.message || '获取数据失败')
    }
  } catch (error) {
    console.error(error)
    ElMessage.error('网络请求异常')
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.pageNum = 1
  getList()
}

// 2. 重置表单
const reset = () => {
  form.value = {
    id: undefined,
    title: '',
    name: '',
    time: '',
    type: '0',
    content: '',
    isTop: 0,
    topSort: 0
  }
  if (formRef.value) formRef.value.resetFields()
}

const handleAdd = () => {
  reset()
  dialog.title = '新增工作通知'
  dialog.visible = true
}

const handleUpdate = (row) => {
  reset()
  form.value = { ...row }
  dialog.title = '编辑工作通知'
  dialog.visible = true
}

// 3. 提交
const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) { ElMessage.warning('请完善表单信息'); return }
      try {
        const res = await axios.post(`${API_BASE}/save`, form.value, {
          headers: getHeaders()
        })
        if (res.data.code === 200) {
          ElMessage.success('操作成功')
          dialog.visible = false
          getList()
        } else {
          ElMessage.error(res.data.message || '保存失败')
        }
      } catch (error) {
        ElMessage.error('网络请求异常')
      }
  })
}

// 4. 删除
const handleDelete = (id) => {
  ElMessageBox.confirm('确定要删除该通知公告吗？', '系统提示', {
    confirmButtonText: '是',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      const res = await axios.delete(`${API_BASE}/${id}`, { headers: getHeaders() })
      if (res.data.code === 200) {
        ElMessage.success('删除成功')
        getList()
      }
    } catch (error) {
      ElMessage.error('请求异常')
    }
  }).catch(() => {})
}

const toggleTop = async (row) => {
  try {
    const { data: res } = await axios.put(`${API_BASE}/${row.id}/top`, {}, { headers: getHeaders() })
    if (res.data?.code === 200 || res.code === 200) {
      ElMessage.success(res.data?.message || res.message || '操作成功')
      getList()
    }
  } catch (e) { ElMessage.error('操作失败') }
}

onMounted(() => {
  getList()
})
</script>

<style scoped>
.app-container {
  padding: 20px;
  background-color: #f5f7fa;
  min-height: 100vh;
}
:deep(.el-card__body) {
  padding: 20px;
}

.operation-buttons {
  display: grid;
  grid-template-columns: 52px 82px 52px;
  gap: 6px;
  align-items: center;
  justify-content: center;
  white-space: nowrap;
}

:deep(.operation-buttons .el-button) {
  width: 100%;
  margin-left: 0;
  justify-content: center;
}
</style>
