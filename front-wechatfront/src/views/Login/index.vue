<template>
  <div class="page">
    <!-- ===== Banner ===== -->
    <div class="banner">
      <img
        v-if="bannerSrc"
        :src="bannerSrc"
        class="banner-img"
        @load="bannerLoaded = true"
        @error="bannerSrc = ''"
        alt="太仓交通"
      />
      <div v-if="!bannerSrc" class="banner-fallback">
        <div class="banner-text">
          <div class="banner-badge">TAICANG TRANSPORT</div>
          <h1 class="banner-title">太仓交通</h1>
          <p class="banner-subtitle">便捷出行 · 一路相伴</p>
        </div>
        <svg class="banner-wave" viewBox="0 0 480 40" preserveAspectRatio="none">
          <path
            d="M0 20 Q60 5 120 15 Q180 28 240 18 Q300 8 360 20 Q420 32 480 16 L480 40 L0 40Z"
            fill="#FFFFFF"
          />
        </svg>
      </div>
    </div>

    <!-- ===== Sections 动态渲染 ===== -->
    <template v-for="(section, index) in pageData" :key="index">
      <div class="section">
        <div class="section-title">
          <div class="title-icon-bar"></div>
          <span class="title-text">{{ section.title }}</span>
        </div>
        <div class="module-grid">
          <div
            class="module-item ripple-container"
            v-for="(item, mIndex) in section.modules"
            :key="index + '-' + mIndex + '-' + item.name"
            :style="{ animationDelay: (index * 0.08 + mIndex * 0.04) + 's' }"
            @click="handleClick($event, item)"
          >
            <!-- 替换为 WeUI 风格容器 -->
            <div class="weui-icon-wrap" v-html="item.icon"></div>
            <span class="module-name">{{ item.name }}</span>
          </div>
        </div>
      </div>

      <!-- 分割线 (除最后一个模块外均显示) -->
      <div class="section-divider" v-if="index < pageData.length - 1"></div>
    </template>

    <!-- ===== Footer ===== -->
    <div class="footer">
      <p class="footer-text">太仓市交通运输局 · 便捷出行服务平台</p>
    </div>
    <div class="footer-safe"></div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'

const bannerSrc = ref('banner.jpg')
const bannerLoaded = ref(false)

/* ===== 独家定制 WeUI 彩色服务宫格图标库 ===== */
const ICONS = {
  // 1. 出行服务 (主打 微信绿 / 出行橙 / 服务蓝)
  bus_micro: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_green" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#3CDA86"/><stop offset="1" stop-color="#07C160"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_green)"/><path d="M14 15C14 13.3431 15.3431 12 17 12H31C32.6569 12 34 13.3431 34 15V32C34 33.6569 32.6569 35 31 35H17C15.3431 35 14 33.6569 14 32V15Z" stroke="#fff" stroke-width="2.5"/><path d="M14 22H34" stroke="#fff" stroke-width="2.5"/><circle cx="20" cy="29" r="2" fill="#fff"/><circle cx="28" cy="29" r="2" fill="#fff"/><path d="M19 12V9H29V12" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/></svg>`,
  taxi: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_orange" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#FFC257"/><stop offset="1" stop-color="#FA9D14"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_orange)"/><path d="M12 26L16.5 16H31.5L36 26" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/><rect x="10" y="26" width="28" height="10" rx="2" stroke="#fff" stroke-width="2.5"/><path d="M19 16V10H29V16" stroke="#fff" stroke-width="2.5"/><circle cx="17" cy="31" r="2" fill="#fff"/><circle cx="31" cy="31" r="2" fill="#fff"/></svg>`,
  bus_manager: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_blue" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#5CB0FF"/><stop offset="1" stop-color="#1485EE"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_blue)"/><path d="M8 20C8 17.7909 9.79086 16 12 16H36C38.2091 16 40 17.7909 40 20V32C40 33.1046 39.1046 34 38 34H10C8.89543 34 8 33.1046 8 32V20Z" stroke="#fff" stroke-width="2.5"/><path d="M14 34V38M34 34V38" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/><circle cx="16" cy="29" r="2.5" fill="#fff"/><circle cx="32" cy="29" r="2.5" fill="#fff"/><path d="M8 22H40" stroke="#fff" stroke-width="2.5"/></svg>`,
  qrcode: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_green2" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#4CD964"/><stop offset="1" stop-color="#07C160"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_green2)"/><rect x="13" y="13" width="9" height="9" rx="2" stroke="#fff" stroke-width="2.5"/><rect x="26" y="13" width="9" height="9" rx="2" stroke="#fff" stroke-width="2.5"/><rect x="13" y="26" width="9" height="9" rx="2" stroke="#fff" stroke-width="2.5"/><rect x="27" y="27" width="3" height="3" fill="#fff"/><rect x="32" y="32" width="3" height="3" fill="#fff"/><rect x="27" y="32" width="3" height="3" fill="#fff"/><rect x="32" y="27" width="3" height="3" fill="#fff"/></svg>`,

  // 2. 高铁视界
  train_high_speed: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_cyan" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#3ACCE1"/><stop offset="1" stop-color="#00A5C4"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_cyan)"/><path d="M24 10C16 10 14 18 14 24V34H34V24C34 18 32 10 24 10Z" stroke="#fff" stroke-width="2.5"/><path d="M16 22H32L33 28H15L16 22Z" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/><path d="M19 34L14 40H34L29 34" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/><path d="M20 32H28" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/></svg>`,
  train_classic: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_purple" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#9891FF"/><stop offset="1" stop-color="#675CFF"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_purple)"/><path d="M18 12H30C32.2091 12 34 13.7909 34 16V34H14V16C14 13.7909 15.7909 12 18 12Z" stroke="#fff" stroke-width="2.5"/><path d="M18 12L24 6L30 12" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/><path d="M14 28H34" stroke="#fff" stroke-width="2.5"/><path d="M19 20H29" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/><path d="M10 34H38" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/></svg>`,
  ticket: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_blue2" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#5CB0FF"/><stop offset="1" stop-color="#1485EE"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_blue2)"/><path d="M12 18C12 15.7909 13.7909 14 16 14H32C34.2091 14 36 15.7909 36 18V21C34.3431 21 33 22.3431 33 24C33 25.6569 34.3431 27 36 27V30C36 32.2091 34.2091 34 32 34H16C13.7909 34 12 32.2091 12 30V27C13.6569 27 15 25.6569 15 24C15 22.3431 13.6569 21 12 21V18Z" stroke="#fff" stroke-width="2.5"/><line x1="21" y1="18" x2="21" y2="30" stroke="#fff" stroke-width="2" stroke-dasharray="2 3"/><rect x="25" y="19" width="6" height="2" fill="#fff"/><rect x="25" y="23" width="6" height="2" fill="#fff"/><rect x="25" y="27" width="4" height="2" fill="#fff"/></svg>`,

  // 3. 水运服务
  notice: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_red" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#FF8282"/><stop offset="1" stop-color="#FA5151"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_red)"/><path d="M14 20V28H19L27 34V14L19 20H14Z" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/><path d="M32 18C33.5 20 33.5 28 32 30" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/><path d="M36 14C39 18 39 30 36 34" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/></svg>`,
  ship: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_cyan2" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#5CE3FF"/><stop offset="1" stop-color="#00BDE6"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_cyan2)"/><path d="M10 28L15 34H33L38 28" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/><path d="M16 28V16L24 12L32 16V28" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/><path d="M24 19V23" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/><path d="M10 38C12 38 13 36 15 36C17 36 18 38 20 38C22 38 23 36 25 36C27 36 28 38 30 38C32 38 33 36 35 36C37 36 38 38 40 38" stroke="#fff" stroke-width="2" stroke-linecap="round"/></svg>`,

  // 4. 服务区资讯
  service_area: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_purple2" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#C698FF"/><stop offset="1" stop-color="#A15DF8"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_purple2)"/><rect x="14" y="14" width="14" height="22" rx="2" stroke="#fff" stroke-width="2.5"/><path d="M28 20H33C34.6569 20 36 21.3431 36 23C36 24.6569 34.6569 26 33 26H28" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/><path d="M19 20H23" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/><path d="M19 26H23" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/><path d="M14 14L21 9L28 14" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/></svg>`,

  // 5. 低空飞行服务
  drone: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_blue3" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#5CD1FF"/><stop offset="1" stop-color="#00A3FF"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_blue3)"/><circle cx="24" cy="24" r="5" stroke="#fff" stroke-width="2.5"/><path d="M20 20L13 13M28 20L35 13M20 28L13 35M28 28L35 35" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/><circle cx="12" cy="12" r="2" fill="#fff"/><circle cx="36" cy="12" r="2" fill="#fff"/><circle cx="12" cy="36" r="2" fill="#fff"/><circle cx="36" cy="36" r="2" fill="#fff"/></svg>`,
  plane_new: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_blue4" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#6BB0FF"/><stop offset="1" stop-color="#2C7DFB"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_blue4)"/><path d="M28 14L24 10L20 14V22L10 28V32L20 29V36L16 39V42L24 40L32 42V39L28 36V29L38 32V28L28 22V14Z" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/></svg>`,

  // 6. 民生出行配套
  steering: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_orange2" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#FFC257"/><stop offset="1" stop-color="#FA9D14"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_orange2)"/><circle cx="24" cy="24" r="14" stroke="#fff" stroke-width="2.5"/><circle cx="24" cy="24" r="4" stroke="#fff" stroke-width="2.5"/><path d="M24 10V20M24 28V38M10 24H20M28 24H38" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/></svg>`,
  wrench: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_gray" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#8C95A8"/><stop offset="1" stop-color="#5A6882"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_gray)"/><path d="M18 20C18 20 21 20 24 17C27 14 31 14 34 17C37 20 37 24 34 27C31 30 27 30 27 30L15 42C13 44 10 44 8 42C6 40 6 37 8 35L20 23C20 23 18 20 18 20Z" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/><circle cx="30" cy="22" r="2" fill="#fff"/></svg>`,
  car_rental: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_yellow" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#FBC84A"/><stop offset="1" stop-color="#F9A002"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_yellow)"/><circle cx="16" cy="24" r="6" stroke="#fff" stroke-width="2.5"/><path d="M22 24H36L36 30H32V24" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/><path d="M28 24V30" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/><circle cx="16" cy="24" r="1.5" fill="#fff"/></svg>`,
  package_box: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_orange3" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#FA9E6B"/><stop offset="1" stop-color="#E87739"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_orange3)"/><path d="M24 10L10 17V31L24 38L38 31V17L24 10Z" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/><path d="M24 38V24M10 17L24 24L38 17" stroke="#fff" stroke-width="2.5" stroke-linejoin="round"/><path d="M17 13.5L31 20.5" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/></svg>`,

  // 7. 紧急救助
  phone_sos: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_red2" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#FF7A7A"/><stop offset="1" stop-color="#FA5151"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_red2)"/><path d="M12 28C12 28 16 36 24 36C32 36 36 28 36 28" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/><path d="M16 23V16C16 13.7909 17.7909 12 20 12H28C30.2091 12 32 13.7909 32 16V23" stroke="#fff" stroke-width="2.5"/><rect x="13" y="23" width="6" height="9" rx="1" stroke="#fff" stroke-width="2.5"/><rect x="29" y="23" width="6" height="9" rx="1" stroke="#fff" stroke-width="2.5"/></svg>`,
  lost_found: `<svg viewBox="0 0 48 48" fill="none"><defs><linearGradient id="bg_green3" x1="0" y1="0" x2="48" y2="48" gradientUnits="userSpaceOnUse"><stop stop-color="#BDE32B"/><stop offset="1" stop-color="#9DC018"/></linearGradient></defs><rect width="48" height="48" rx="14" fill="url(#bg_green3)"/><circle cx="22" cy="22" r="9" stroke="#fff" stroke-width="2.5"/><path d="M28 28L36 36" stroke="#fff" stroke-width="3" stroke-linecap="round"/><path d="M19 20C19 18.3431 20.3431 17 22 17C23.6569 17 25 18.3431 25 20C25 21.5 22 23 22 24V25" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/><circle cx="22" cy="28" r="1.5" fill="#fff"/></svg>`
}

/* ===== 核心页面数据映射组合 ===== */
const pageData = ref([
  {
    title: '出行服务',
    modules: [
      { name: '太仓微公交', icon: ICONS.bus_micro, url: '' },
      { name: '优点出行', icon: ICONS.taxi, url: '' },
      { name: '巴士管家', icon: ICONS.bus_manager, url: '' },
      { name: '乘车码', icon: ICONS.qrcode, url: '' }
    ]
  },
  {
    title: '高铁视界',
    modules: [
      { name: '太仓站总览', icon: ICONS.train_high_speed, url: 'taicangStation' },
      { name: '太仓南站总览', icon: ICONS.train_classic, url: '/taicangStation2' },
      { name: '12306', icon: ICONS.ticket, url: 'https://www.12306.cn' }
    ]
  },
  {
    title: '水运服务',
    modules: [
      { name: '公告', icon: ICONS.notice, url: '/workNotice' },
      { name: '船讯通', icon: ICONS.ship, url: '' }
    ]
  },
  {
    title: '交通服务区资讯',
    modules: [
      { name: '204国道服务区', icon: ICONS.service_area, url: '/parking204' }
    ]
  },
  {
    title: '低空飞行服务',
    modules: [
      { name: '无人机系统', icon: ICONS.drone, url: '' }, // 缩短字数排版更美观
      { name: '新空飞行', icon: ICONS.plane_new, url: '' }
    ]
  },
  {
    title: '民生出行配套',
    modules: [
      { name: '我要学车', icon: ICONS.steering, url: '/learnDriving' },
      { name: '我要修车', icon: ICONS.wrench, url: '/repairCar' },
      { name: '我要租车', icon: ICONS.car_rental, url: '/rentCar' },
      { name: '我要寄快递', icon: ICONS.package_box, url: '' }
    ]
  },
  {
    title: '紧急救助',
    modules: [
      { name: '应急电话速查', icon: ICONS.phone_sos, url: '/emergencyPhone' },
      { name: '失物招领公示', icon: ICONS.lost_found, url: '/lostProperty' }
    ]
  }
])

/* 波纹特效 (保留优良体验) */
const createRipple = (e) => {
  const el = e.currentTarget
  const ripple = document.createElement('span')
  const rect = el.getBoundingClientRect()
  const size = Math.max(rect.width, rect.height)
  ripple.style.width = ripple.style.height = size + 'px'
  ripple.style.left = e.clientX - rect.left - size / 2 + 'px'
  ripple.style.top = e.clientY - rect.top - size / 2 + 'px'
  ripple.className = 'ripple'
  el.appendChild(ripple)
  ripple.addEventListener('animationend', () => ripple.remove())
}

const handleClick = (e, item) => {
  createRipple(e)

  if (item.url) {
    window.location.href = item.url
    return
  }

  ElMessage({
    message: `正在进入「${item.name}」`,
    type: 'success',
    duration: 1500,
    offset: 60
  })
}
</script>

<style>
@import url('https://fonts.googleapis.com/css2?family=Noto+Sans+SC:wght@400;500;700&display=swap');

:root {
  --primary: #07c160; /* 调整为微信体系的主绿，也可保留原版蓝 #2563eb */
  --bg: #f7f7f7; /* WeUI 经典浅灰背景 */
  --card: #ffffff;
  --text: rgba(0, 0, 0, 0.9); /* WeUI 深色字体规范 */
  --text-muted: rgba(0, 0, 0, 0.5);
}

body {
  margin: 0;
  padding: 0;
  font-family: -apple-system, BlinkMacSystemFont, 'Helvetica Neue', Helvetica, 'Segoe UI', Arial, 'Noto Sans SC', sans-serif;
  background: var(--bg);
  -webkit-font-smoothing: antialiased;
}

* {
  box-sizing: border-box;
  -webkit-tap-highlight-color: transparent;
}
</style>

<style scoped>
.page {
  max-width: 480px;
  margin: 0 auto;
  min-height: 100vh;
  background: var(--card);
  position: relative;
  overflow-x: hidden;
}

/* ===== Banner ===== */
.banner {
  position: relative;
  width: 100%;
  height: 220px;
  overflow: hidden;
}

.banner-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.banner-fallback {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #0b1d3a 0%, #163a7a 40%, #2563eb 80%, #60a5fa 100%);
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
}

.banner-wave {
  position: absolute;
  bottom: -1px;
  left: 0;
  width: 100%;
  height: 40px;
}

.banner-text {
  position: relative;
  z-index: 2;
  text-align: center;
  color: #fff;
}

.banner-badge {
  display: inline-block;
  padding: 4px 16px;
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(8px);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 20px;
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 2px;
  margin-bottom: 12px;
}

.banner-title {
  font-size: 28px;
  font-weight: 700;
  letter-spacing: 4px;
  text-shadow: 0 2px 12px rgba(0, 0, 0, 0.2);
  margin-bottom: 8px;
}

.banner-subtitle {
  font-size: 13px;
  font-weight: 400;
  color: rgba(255, 255, 255, 0.8);
  letter-spacing: 4px;
}

/* ===== Section ===== */
.section {
  padding: 24px 20px 20px;
}

.section-title {
  display: flex;
  align-items: center;
  margin-bottom: 24px;
  padding: 0 4px;
}

.title-icon-bar {
  width: 4px;
  height: 16px;
  background: var(--primary);
  border-radius: 2px;
  margin-right: 10px;
  flex-shrink: 0;
}

.title-text {
  font-size: 17px;
  font-weight: 600;
  color: var(--text);
}

/* ===== Module Grid ===== */
.module-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px 0;
  justify-items: center;
}

.module-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  cursor: pointer;
  width: 100%;
  opacity: 0;
  animation: moduleFadeIn 0.5s ease forwards;
}

@keyframes moduleFadeIn {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

/* ===== WeUI 风格彩色图标外壳 ===== */
.weui-icon-wrap {
  width: 42px;
  height: 42px;
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.15s ease, opacity 0.15s ease;
}

.module-item:active .weui-icon-wrap {
  transform: scale(0.85);
  opacity: 0.8;
}

/* 让 SVG 撑满容器 */
:deep(.weui-icon-wrap svg) {
  width: 100%;
  height: 100%;
  display: block;
}

.module-name {
  font-size: 13px;
  font-weight: 400;
  color: var(--text);
  text-align: center;
  max-width: 90px;
  line-height: 1.2;
}

/* ===== Divider (WeUI 极简风分割线) ===== */
.section-divider {
  height: 8px;
  background: var(--bg);
}

/* ===== Footer ===== */
.footer {
  padding: 30px 20px;
  text-align: center;
  background: var(--bg);
}

.footer-text {
  font-size: 12px;
  color: var(--text-muted);
}

.footer-safe {
  height: env(safe-area-inset-bottom, 16px);
  background: var(--bg);
}

/* ===== Ripple ===== */
.ripple-container {
  position: relative;
  overflow: hidden;
  border-radius: 8px; /* 限制波纹扩散边界 */
}

:deep(.ripple) {
  position: absolute;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.05); /* 黑色淡波纹更贴合浅色底 */
  transform: scale(0);
  animation: rippleEffect 0.5s linear;
  pointer-events: none;
}

@keyframes rippleEffect {
  to {
    transform: scale(3);
    opacity: 0;
  }
}

/* ===== Responsive ===== */
@media (max-width: 360px) {
  .banner {
    height: 180px;
  }
  .weui-icon-wrap {
    width: 38px;
    height: 38px;
  }
  .module-name {
    font-size: 12px;
  }
  .section {
    padding: 20px 12px 16px;
  }
}

@media (min-width: 481px) {
  .page {
    border-left: 1px solid #e5e7eb;
    border-right: 1px solid #e5e7eb;
  }
}
</style>
