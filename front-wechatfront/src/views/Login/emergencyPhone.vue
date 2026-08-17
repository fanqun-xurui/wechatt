<template>
  <div class="emergency-container">
    <!-- 顶部装饰条 -->
    <div class="gov-top-bar"></div>

    <header class="header">
      <div class="title-wrapper">
        <el-icon class="title-icon"><PhoneFilled /></el-icon>
        <h1>应急电话速查服务</h1>
      </div>
      <p class="subtitle">便民利民 · 快速响应 · 全心全意为人民服务</p>
    </header>

    <div class="table-wrapper" v-loading="loading">
      <el-table
        :data="phoneList"
        style="width: 100%"
        border
        :header-cell-style="{ background: '#f8f9fc', color: '#1b3a6d', fontWeight: 'bold' }"
      >
        <el-table-column type="index" label="序号" width="70" align="center" />

        <el-table-column prop="name" label="机构名称" min-width="120">
          <template #default="scope">
            <span class="org-name">{{ scope.row.name }}</span>
          </template>
        </el-table-column>

        <!-- 修改点：取消 align="center"，靠样式控制内部对齐 -->
        <el-table-column label="联系电话" min-width="160">
          <template #default="scope">
            <div class="phone-cell">
              <span class="phone-number">{{ scope.row.iphone }}</span>
              <el-button
                type="primary"
                link
                @click="copyPhoneNumber(scope.row.iphone)"
                title="点击复制"
                class="copy-btn"
              >
                <el-icon class="copy-icon-btn"><DocumentCopy /></el-icon>
              </el-button>
            </div>
          </template>
        </el-table-column>

        <template #empty>
          <el-empty description="暂无应急电话记录" />
        </template>
      </el-table>
    </div>

    <footer class="footer">
      <div class="divider"></div>
      <p>温馨提示：如遇紧急情况，请保持冷静，准确描述位置与情况</p>
      <p class="copyright">© 电子政务应急服务平台</p>
    </footer>
  </div>
</template>

<script setup>
// 逻辑部分完全不动
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { DocumentCopy, PhoneFilled } from '@element-plus/icons-vue'
import axios from 'axios'

const phoneList = ref([])
const loading = ref(false)

const fetchPhoneList = async () => {
  loading.value = true
  try {
    const response = await axios.get('/api/v1/public/emergencyPhone/all')
    if (response.data && response.data.code === 200) {
      phoneList.value = response.data.data
    } else {
      ElMessage.error(response.data.message || '获取数据失败')
    }
  } catch (error) {
    console.error('API Error:', error)
    ElMessage.error('网络请求失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchPhoneList()
})

const copyPhoneNumber = async (text) => {
  if (!text) return
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success(`号码 ${text} 已复制`)
  } catch (err) {
    const textArea = document.createElement("textarea")
    textArea.value = text
    document.body.appendChild(textArea)
    textArea.select()
    document.execCommand('copy')
    document.body.removeChild(textArea)
    ElMessage.success('复制成功')
  }
}
</script>

<style scoped>
.emergency-container {
  max-width: 700px;
  margin: 0 auto;
  padding: 0 0 30px 0;
  background-color: #f0f3f7;
  min-height: 100vh;
  font-family: "PingFang SC", "Microsoft YaHei", sans-serif;
}

.gov-top-bar {
  height: 6px;
  background: linear-gradient(90deg, #1b3a6d 0%, #2c5ba9 100%);
  width: 100%;
}

.header {
  text-align: center;
  padding: 40px 20px 30px;
  background: #fff;
  border-bottom: 1px solid #dcdfe6;
  margin-bottom: 20px;
}

.title-wrapper {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  margin-bottom: 10px;
}

.title-icon {
  font-size: 28px;
  color: #1b3a6d;
}

.header h1 {
  font-size: 1.8rem;
  color: #1b3a6d;
  margin: 0;
  letter-spacing: 2px;
  font-weight: 700;
}

.subtitle {
  font-size: 0.9rem;
  color: #909399;
  margin: 5px 0 0;
}

.table-wrapper {
  margin: 0 20px;
  background: #ffffff;
  padding: 10px;
  border-radius: 4px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
  border-top: 3px solid #1b3a6d;
}

.org-name {
  color: #303133;
  font-weight: 500;
  padding-left: 5px;
}

/* 核心对齐样式优化 */
.phone-cell {
  display: flex;
  align-items: center;
  justify-content: space-between; /* 确保内容两端分布 */
  padding: 0 5px; /* 增加左右内边距 */
  width: 100%;
  box-sizing: border-box;
}

.phone-number {
  font-family: "Arial Black", sans-serif;
  font-weight: bold;
  font-size: 1.1rem;
  color: #d32f2f;
  text-align: left; /* 数字左对齐 */
  flex: 1; /* 占据剩余空间 */
}

.copy-btn {
  margin-left: 10px; /* 与数字保持间距 */
  padding: 0;
}

.copy-icon-btn {
  font-size: 18px;
  transition: all 0.2s;
  color: #1b3a6d; /* 使用政府蓝 */
}

.copy-icon-btn:hover {
  transform: scale(1.1);
  color: #2c5ba9;
}

.footer {
  text-align: center;
  margin-top: 40px;
  padding: 0 20px;
}

.divider {
  height: 1px;
  background: #dcdfe6;
  width: 60%;
  margin: 0 auto 15px;
}

.footer p {
  color: #606266;
  font-size: 0.85rem;
  margin: 5px 0;
}

.copyright {
  color: #909399 !important;
  font-size: 0.75rem !important;
  margin-top: 10px !important;
}

@media (max-width: 480px) {
  .header h1 {
    font-size: 1.4rem;
  }
  .table-wrapper {
    margin: 0 10px;
  }
}
</style>
