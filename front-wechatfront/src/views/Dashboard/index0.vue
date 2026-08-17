<template>
  <div class="directory-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>监控目录管理 (联动监控巡检)</span>
          <!-- <el-button type="primary" @click="fetchData">刷新数据</el-button> -->
        </div>
      </template>

      <el-table :data="tableData" v-loading="loading" border stripe>
        <el-table-column
          type="index"
          label="序号"
          width="80"
          align="center"
        >
        </el-table-column>

        <el-table-column prop="name" label="目录名称" min-width="180" />

        <el-table-column prop="status" label="当前状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === '1' ? 'success' : 'info'">
              {{ row.status === '1' ? '已启用' : '已禁用' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="150" fixed="right" align="center">
          <template #default="{ row }">
            <el-button
              v-if="row.status === '0'"
              type="success"
              link
              @click="handleToggleStatus(row, '1')"
            >
              启动
            </el-button>
            <el-button
              v-else
              type="danger"
              link
              @click="handleToggleStatus(row, '0')"
            >
              停止
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'
import Cookies from 'js-cookie' // 需确保已安装：npm install js-cookie

const loading = ref(false)
const tableData = ref([])

// 获取请求头 Helper 函数
const getHeaders = () => {
  const token = Cookies.get('token')
  return {
    'Authorization': `Bearer ${token}`
  }
}

// 获取目录列表
const fetchData = async () => {
  loading.value = true
  try {
    // GET 请求：headers 在第二个参数的配置对象中
    const res = await axios.get('/api/v1/directory/getDirectory', {
      headers: getHeaders()
    })

    // 数据存放在 res.data.data
    tableData.value = res.data.data || []
  } catch (error) {
    ElMessage.error('获取目录数据失败')
    console.error(error)
  } finally {
    loading.value = false
  }
}

// 切换状态逻辑
const handleToggleStatus = (row, newStatus) => {
  const actionText = newStatus === '1' ? '启用' : '停止'

  ElMessageBox.confirm(
    `确定要${actionText}目录“${row.name}”吗？这将会同步修改所属的所有监控设备状态。`,
    '状态联动确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: newStatus === '1' ? 'warning' : 'error',
    }
  ).then(async () => {
    try {
      // POST 请求：headers 在第三个参数的配置对象中 (第二个参数是 body 数据)
      const res = await axios.post(
        '/api/v1/directory/updateStatusWithMonitor',
        {
          id: row.id, // 虽然不显示ID，但传参仍需ID
          status: newStatus
        },
        {
          headers: getHeaders()
        }
      )

      if (res.data.code === 200) {
        ElMessage.success(`${actionText}成功`)
        fetchData() // 刷新列表
      } else {
        ElMessage.error(res.data.msg || '操作失败')
      }
    } catch (error) {
      if (error.response && error.response.status === 401) {
        ElMessage.error('登录已过期，请重新登录')
      } else {
        ElMessage.error('网络请求失败')
      }
      console.error(error)
    }
  }).catch(() => {
    // 点击取消不执行任何操作
  })
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.directory-container {
  padding: 20px;
}
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
/* 优化：序号数字居中 */
.serial-number {
  font-family: monospace;
}
</style>
