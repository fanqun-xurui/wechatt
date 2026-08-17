<!-- App.vue -->
<template>
  <div class="home">
    <!-- 1. 全屏轮播图 -->
    <el-carousel height="100vh" :interval="5000">
      <el-carousel-item v-for="(item, index) in banners" :key="index">
        <div class="banner-item" :style="{ backgroundImage: `url(${item})` }">
          <div class="banner-overlay">
            <h1 class="title">太仓市大数据有限公司</h1>
            <p class="subtitle">智慧城市 • 数据赋能 • 创新未来</p>
          </div>
        </div>
      </el-carousel-item>
    </el-carousel>

    <!-- 2. 三个平台入口按钮 -->
    <div class="platform-container">
      <div class="platform-card" @click="goTo('/contract')">
        <el-icon :size="60" color="#409EFF"><Document /></el-icon>
        <h3>合同管理平台</h3>
        <p>电子合同 • 合同全生命周期管理</p>
      </div>
      <div class="platform-card" @click="goTo('/idc')">
        <el-icon :size="60" color="#67C23A"><OfficeBuilding /></el-icon>
        <h3>机房运维平台</h3>
        <p>机房监控 • 运维自动化 • 故障预警</p>
      </div>
      <div class="platform-card" @click="goTo('/assets')">
        <el-icon :size="60" color="#E6A23C"><Box /></el-icon>
        <h3>资产盘点平台</h3>
        <p>固定资产 • 盘点 • 数据可视化</p>
      </div>
    </div>

    <!-- 页脚 -->
    <footer class="footer">
      <p>© 2025 太仓市大数据有限公司 苏ICP备xxxxxxx号</p>
    </footer>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { Document, OfficeBuilding, Box } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

// 轮播图图片（请替换成你们自己的图片链接或本地路径）
const banners = ref([
  '/img0/bg2.jpg',
  '/img0/bg3.jpg',
  '/img0/bg4.png',
  // 如果没有外链，可使用本地 public 文件夹里的图片
  // '/images/banner1.jpg',
  // '/images/banner2.jpg',
  // '/images/banner3.jpg',
])

// 跳转（实际项目中请使用 vue-router）
const goTo = (path) => {
  // 如果已有路由
  // router.push(path)

  // 这里演示用新窗口打开（正式项目建议使用路由）
  const routes = {
    '/contract': import.meta.env.VITE_CONTRACT_URL || '',
    '/idc': import.meta.env.VITE_IDC_URL || '',
    '/assets': import.meta.env.VITE_ASSETS_URL || '',
  }
  if (routes[path]) {
    window.open(routes[path], '_blank')
  } else {
    ElMessage.info('即将上线，敬请期待！')
  }
}
</script>

<style scoped>
/* 轮播图样式 */
.banner-item {
  width: 100%;
  height: 100%;
  background-size: cover;
  background-position: center;
  position: relative;
}
.banner-overlay {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  text-align: center;
  color: #fff;
  text-shadow: 0 2px 10px rgba(0, 0, 0, 0.6);
}
.title {
  font-size: 4rem;
  font-weight: 700;
  margin-bottom: 1rem;
}
.subtitle {
  font-size: 2rem;
  opacity: 0.9;
}

/* 平台入口容器 */
.platform-container {
  max-width: 1200px;
  margin: -100px auto 80px;
  padding: 0 20px;
  display: flex;
  justify-content: center;
  gap: 40px;
  flex-wrap: wrap;
  position: relative;
  z-index: 10;
}
.platform-card {
  width: 320px;
  background: #fff;
  border-radius: 16px;
  padding: 40px 30px;
  text-align: center;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.15);
  cursor: pointer;
  transition: all 0.3s ease;
}
.platform-card:hover {
  transform: translateY(-12px);
  box-shadow: 0 20px 40px rgba(0, 0, 0, 0.2);
}
.platform-card h3 {
  margin: 20px 0 12px;
  font-size: 1.8rem;
  color: #303133;
}
.platform-card p {
  color: #909399;
  font-size: 1rem;
  line-height: 1.6;
}

/* 页脚 */
.footer {
  background: #1a1a1a;
  color: #aaa;
  text-align: center;
  padding: 30px 0;
  font-size: 0.9rem;
}

/* 响应式 */
@media (max-width: 768px) {
  .title {
    font-size: 2.6rem;
  }
  .subtitle {
    font-size: 1.4rem;
  }
  .platform-container {
    margin-top: -60px;
    gap: 20px;
  }
  .platform-card {
    width: 100%;
    max-width: 340px;
  }
}
</style>
