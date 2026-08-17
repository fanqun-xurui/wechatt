<template>
  <div class="permission-page">
    <div class="page-header">
      <div>
        <h2>配置权限</h2>
        <p>管理平台账号及其可查看、可操作的业务模块</p>
      </div>
      <div class="header-actions">
        <el-input
          v-model="keyword"
          clearable
          placeholder="搜索账号或姓名"
          class="search-input"
          @keyup.enter="search"
          @clear="search"
        >
          <template #append>
            <el-button @click="search"><el-icon><Search /></el-icon></el-button>
          </template>
        </el-input>
        <el-button type="success" @click="openCreate">新增账号</el-button>
      </div>
    </div>

    <div class="role-descriptions">
      <el-tag type="primary">水运人员</el-tag><span>仅水运服务</span>
      <el-tag type="warning">运营人员</el-tag><span>交通看板、民生出行、紧急救助</span>
      <el-tag type="danger">管理人员</el-tag><span>全部模块及配置权限</span>
    </div>

    <el-table v-loading="loading" :data="users" border stripe>
      <el-table-column prop="userName" label="账号" min-width="145" show-overflow-tooltip />
      <el-table-column prop="realName" label="姓名" min-width="110" show-overflow-tooltip>
        <template #default="scope">{{ scope.row.realName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="roleName" label="权限" min-width="115" align="center">
        <template #default="scope">
          <el-tag :type="roleTagType(scope.row.role)">{{ scope.row.roleName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="statusName" label="状态" width="95" align="center">
        <template #default="scope">
          <el-tag :type="scope.row.enabled ? 'success' : 'info'">
            {{ scope.row.enabled ? '正常' : '已拉黑' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="updatedAt" label="更新时间" min-width="165" align="center">
        <template #default="scope">{{ formatTime(scope.row.updatedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="220" align="center" fixed="right">
        <template #default="scope">
          <div class="operation-buttons">
            <el-button link type="primary" @click="openEdit(scope.row)">编辑</el-button>
            <el-button
              link
              :type="scope.row.enabled ? 'warning' : 'success'"
              @click="toggleStatus(scope.row)"
            >
              {{ scope.row.enabled ? '拉黑' : '解除拉黑' }}
            </el-button>
            <el-button link type="danger" @click="deleteUser(scope.row)">删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <div class="pagination">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @current-change="fetchUsers"
        @size-change="handleSizeChange"
      />
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="账号" prop="userName">
          <el-input v-model="form.userName" maxlength="64" placeholder="请输入登录账号" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="form.realName" maxlength="64" placeholder="选填" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="form.password"
            type="password"
            maxlength="64"
            show-password
            autocomplete="new-password"
            :placeholder="dialog.mode === 'create' ? '请输入不少于6位的密码' : '不修改请留空'"
          />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="form.confirmPassword"
            type="password"
            maxlength="64"
            show-password
            autocomplete="new-password"
            :placeholder="dialog.mode === 'create' ? '请再次输入密码' : '填写密码时需要确认'"
          />
        </el-form-item>
        <el-form-item label="权限" prop="role">
          <el-select v-model="form.role" placeholder="请选择权限" style="width: 100%">
            <el-option
              v-for="item in roleOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.enabled">
            <el-radio :value="true">正常</el-radio>
            <el-radio :value="false">拉黑</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import service from '@/utils/request.js'

const roleOptions = [
  { label: '水运人员', value: 'water' },
  { label: '运营人员', value: 'operator' },
  { label: '管理人员', value: 'admin' }
]

const users = ref([])
const total = ref(0)
const loading = ref(false)
const submitting = ref(false)
const keyword = ref('')
const formRef = ref(null)
const query = reactive({ pageNum: 1, pageSize: 10 })
const dialog = reactive({ visible: false, title: '', mode: 'create' })
const form = reactive({
  id: '',
  userName: '',
  realName: '',
  password: '',
  confirmPassword: '',
  role: '',
  enabled: true
})

const validatePassword = (rule, value, callback) => {
  if (dialog.mode === 'create' && !value) {
    callback(new Error('请输入密码'))
    return
  }
  if (value && value.length < 6) {
    callback(new Error('密码不能少于6个字符'))
    return
  }
  callback()
}

const validateConfirmPassword = (rule, value, callback) => {
  if (value && !form.password) {
    callback(new Error('请先输入新密码'))
    return
  }
  if (form.password && value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
    return
  }
  if (dialog.mode === 'create' && !value) {
    callback(new Error('请再次输入密码'))
    return
  }
  callback()
}

const rules = {
  userName: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ validator: validatePassword, trigger: 'blur' }],
  confirmPassword: [{ validator: validateConfirmPassword, trigger: 'blur' }],
  role: [{ required: true, message: '请选择权限', trigger: 'change' }]
}

async function fetchUsers() {
  loading.value = true
  try {
    const response = await service.get('/v1/permissions/users', {
      params: { ...query, keyword: keyword.value || undefined },
      showLoading: false
    })
    users.value = response.data || []
    total.value = response.paging?.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  fetchUsers()
}

function handleSizeChange() {
  query.pageNum = 1
  fetchUsers()
}

function resetForm() {
  Object.assign(form, {
    id: '',
    userName: '',
    realName: '',
    password: '',
    confirmPassword: '',
    role: '',
    enabled: true
  })
  formRef.value?.clearValidate()
}

function openCreate() {
  resetForm()
  dialog.mode = 'create'
  dialog.title = '新增账号'
  dialog.visible = true
}

function openEdit(row) {
  resetForm()
  Object.assign(form, {
    id: row.id,
    userName: row.userName,
    realName: row.realName || '',
    role: row.role,
    enabled: row.enabled
  })
  dialog.mode = 'edit'
  dialog.title = '编辑账号'
  dialog.visible = true
}

async function submitForm() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const payload = {
      userName: form.userName.trim(),
      realName: form.realName.trim(),
      password: form.password || undefined,
      role: form.role,
      enabled: form.enabled
    }
    if (dialog.mode === 'create') {
      await service.post('/v1/permissions/users', payload, { showLoading: false })
      ElMessage.success('账号新增成功')
    } else {
      await service.put(`/v1/permissions/users/${form.id}`, payload, { showLoading: false })
      ElMessage.success('账号修改成功')
    }
    dialog.visible = false
    await fetchUsers()
  } catch {
    // 请求层已统一展示具体错误信息，保留弹窗供用户修正。
  } finally {
    submitting.value = false
  }
}

async function toggleStatus(row) {
  const enabled = !row.enabled
  const action = enabled ? '解除拉黑' : '拉黑'
  try {
    await ElMessageBox.confirm(
      enabled
        ? `确定解除账号“${row.userName}”的拉黑状态吗？`
        : `确定拉黑账号“${row.userName}”吗？该账号将立即无法继续访问管理平台。`,
      `${action}确认`,
      {
        confirmButtonText: action,
        cancelButtonText: '取消',
        type: enabled ? 'warning' : 'error'
      }
    )
  } catch {
    return
  }
  try {
    await service.put(`/v1/permissions/users/${row.id}/status`, { enabled }, { showLoading: false })
    ElMessage.success(`${action}成功`)
    await fetchUsers()
  } catch {
    // 请求层已统一展示具体错误信息。
  }
}

async function deleteUser(row) {
  try {
    await ElMessageBox.confirm(
      `确定永久删除账号“${row.userName}”吗？删除后无法恢复。`,
      '删除确认',
      {
        confirmButtonText: '删除',
        cancelButtonText: '取消',
        type: 'error'
      }
    )
  } catch {
    return
  }
  try {
    await service.delete(`/v1/permissions/users/${row.id}`, { showLoading: false })
    ElMessage.success('账号删除成功')
    if (users.value.length === 1 && query.pageNum > 1) query.pageNum--
    await fetchUsers()
  } catch {
    // 请求层已统一展示具体错误信息。
  }
}

function roleTagType(role) {
  if (role === 'admin') return 'danger'
  if (role === 'operator') return 'warning'
  if (role === 'water') return 'primary'
  return 'info'
}

function formatTime(value) {
  return value ? String(value).replace('T', ' ').substring(0, 19) : '-'
}

onMounted(fetchUsers)
</script>

<style scoped>
.permission-page { padding: 24px; min-height: 100%; background: #fff; box-sizing: border-box; }
.page-header { display: flex; justify-content: space-between; align-items: center; gap: 20px; margin-bottom: 18px; }
.page-header h2 { margin: 0 0 6px; }
.page-header p { margin: 0; color: #909399; }
.header-actions { display: flex; align-items: center; gap: 10px; }
.search-input { width: 260px; }
.role-descriptions { display: flex; align-items: center; gap: 8px; padding: 12px 16px; margin-bottom: 18px; border-radius: 8px; background: #f5f7fa; color: #606266; font-size: 13px; }
.role-descriptions span { margin-right: 14px; }
.pagination { display: flex; justify-content: flex-end; margin-top: 20px; }
.operation-buttons { display: grid; grid-template-columns: 48px 82px 48px; gap: 6px; align-items: center; justify-content: center; white-space: nowrap; }
:deep(.operation-buttons .el-button) { width: 100%; margin-left: 0; justify-content: center; }
@media (max-width: 760px) {
  .page-header, .role-descriptions { align-items: flex-start; flex-direction: column; }
  .header-actions { width: 100%; align-items: stretch; flex-direction: column; }
  .search-input { width: 100%; }
}
</style>
