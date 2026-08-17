<template>
  <div class="app-container">
    <el-card>
      <!-- 搜索和新增按钮 -->
      <div class="filter-container" style="margin-bottom: 20px; display: flex; justify-content: space-between;">
        <div class="left">
          <el-input
            v-model="queryParams.name"
            placeholder="搜索名称"
            style="width: 200px; margin-right: 10px;"
            clearable
            @clear="handleQuery"
            @keyup.enter="handleQuery"
          />
          <el-button type="primary" @click="handleQuery">查询</el-button>
        </div>
        <div>
          <el-button type="success" @click="handleAdd">新增应急电话</el-button>
        </div>
      </div>

      <!-- 表格 -->
      <el-table v-loading="loading" :data="list" border stripe style="width: 100%">
        <el-table-column label="排序" prop="sort" width="80" align="center" />
        <el-table-column label="单位名称" prop="name" align="center" />
        <el-table-column label="电话号码" prop="iphone" align="center" />
        <el-table-column label="创建时间" prop="createdAt" align="center" width="180" />

        <el-table-column label="操作" align="center" width="300">
          <template #default="scope">
            <el-button link type="primary" @click="handleUpdate(scope.row)">编辑</el-button>
            <el-button
              link
              type="warning"
              :disabled="scope.$index === 0 && queryParams.pageNum === 1"
              @click="handleMove(scope.row.id, 'up')"
            >上移</el-button>
            <el-button
              link
              type="warning"
              @click="handleMove(scope.row.id, 'down')"
            >下移</el-button>
            <el-button link type="danger" @click="handleDelete(scope.row.id)">删除</el-button>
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
    <el-dialog :title="dialog.title" v-model="dialog.visible" width="500px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="单位名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入名称" />
        </el-form-item>
        <el-form-item label="应急电话" prop="iphone">
          <el-input v-model="form.iphone" placeholder="请输入电话号码" />
        </el-form-item>
        <el-form-item label="排序值" prop="sort">
          <el-input-number v-model="form.sort" :min="1" />
          <div style="font-size: 12px; color: #909399;">值越小越靠前</div>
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

// 配置
const API_BASE = '/api/v1/emergencyPhone'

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
  name: ''
})

const dialog = reactive({
  title: '',
  visible: false
})

const form = ref({
  id: undefined,
  name: '',
  iphone: '',
  sort: 1
})

const rules = {
  name: [{ required: true, message: '名称不能为空', trigger: 'blur' }],
  iphone: [{ required: true, message: '电话不能为空', trigger: 'blur' }]
}

// 1. 获取列表
const getList = async () => {
  loading.value = true
  try {
    const response = await axios.get(`${API_BASE}/list`, {
      headers: getHeaders(),
      params: queryParams
    })

    // 假设后端返回结构是 Resp 类封装的格式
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
    name: '',
    iphone: '',
    sort: list.value.length > 0 ? Math.max(...list.value.map(i => i.sort)) + 1 : 1
  }
  if (formRef.value) formRef.value.resetFields()
}

const handleAdd = () => {
  reset()
  dialog.title = '新增应急电话'
  dialog.visible = true
}

const handleUpdate = (row) => {
  reset()
  form.value = { ...row }
  dialog.title = '编辑应急电话'
  dialog.visible = true
}

// 3. 提交新增或修改
const submitForm = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      try {
        if (form.value.id) {
          // 修改
          const res = await axios.put(`${API_BASE}/update`, form.value, { headers: getHeaders() })
          if (res.data.code === 200) ElMessage.success('修改成功')
        } else {
          // 新增
          const res = await axios.post(`${API_BASE}/add`, form.value, { headers: getHeaders() })
          if (res.data.code === 200) ElMessage.success('新增成功')
        }
        dialog.visible = false
        getList()
      } catch (error) {
        ElMessage.error('保存失败')
      }
    }
  })
}

// 4. 删除
const handleDelete = (id) => {
  ElMessageBox.confirm('数据删除后无法恢复，确定删除吗？', '系统提示', {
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
      ElMessage.error('删除操作失败')
    }
  }).catch(() => {})
}

// 5. 排序移动
const handleMove = async (id, direction) => {
  try {
    // 采用 query string 传参方式，符合后端 @RequestParam 接收
    const res = await axios.post(`${API_BASE}/move`, null, {
      headers: getHeaders(),
      params: { id, direction }
    })
    if (res.data.code === 200) {
      ElMessage.success('排序已更新')
      getList()
    }
  } catch (error) {
    ElMessage.error('移动失败')
  }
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
.filter-container {
  display: flex;
  align-items: center;
}
</style>
