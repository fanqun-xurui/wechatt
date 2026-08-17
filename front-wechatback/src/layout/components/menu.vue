<template>
  <div class="logo-container flex-center">
    <img class="logo-icon" src="../../../public/img/logo.png" />
    <span v-if="!isCollapse">管理平台</span>
  </div>

  <el-menu
    :default-active="$route.path"
    class="el-menu-vertical-demo"
    router
    unique-opened
    :collapse="isCollapse"
    @select="changeMenu"
  >
    <el-sub-menu v-if="canSee(['water', 'admin'])" class="light-submenu" index="/waterTransportService">
      <template #title>
        <el-icon><Ship /></el-icon>
        <span>水运服务</span>
      </template>
      <el-menu-item index="/workNotice">
        <el-icon><Notification /></el-icon>
        <template #title>作业公告</template>
      </el-menu-item>
    </el-sub-menu>

    <el-sub-menu v-if="canSee(['operator', 'admin'])" class="traffic-submenu" index="/trafficBoard">
      <template #title>
        <el-icon><DataAnalysis /></el-icon>
        <span>交通看板</span>
      </template>
      <el-menu-item class="traffic-menu-item" index="/trafficParking204">
        <el-icon><Guide /></el-icon>
        <template #title>204国道服务区</template>
      </el-menu-item>
      <el-menu-item class="traffic-menu-item" index="/trafficTaicangSouth">
        <el-icon><Location /></el-icon>
        <template #title>太仓南站</template>
      </el-menu-item>
      <el-menu-item class="traffic-menu-item" index="/trafficTaicang">
        <el-icon><OfficeBuilding /></el-icon>
        <template #title>太仓站</template>
      </el-menu-item>
    </el-sub-menu>

    <el-sub-menu v-if="canSee(['operator', 'admin'])" class="light-submenu" index="/dataAnalysis">
      <template #title>
        <span class="analysis-menu-icon" aria-hidden="true">
          <svg viewBox="0 0 24 24" focusable="false">
            <rect x="2.5" y="3.5" width="19" height="17" rx="2.5" />
            <path d="M5.5 16.5 9.3 12.4l3 2.1 5.7-6" />
            <circle cx="5.5" cy="16.5" r="1" />
            <circle cx="9.3" cy="12.4" r="1" />
            <circle cx="12.3" cy="14.5" r="1" />
            <circle cx="18" cy="8.5" r="1" />
          </svg>
        </span>
        <span>数据分析</span>
      </template>
      <el-menu-item index="/analysisTaicangStation"><el-icon><OfficeBuilding /></el-icon><template #title>太仓站总览</template></el-menu-item>
      <el-menu-item index="/analysisTaicangSouthStation"><el-icon><Location /></el-icon><template #title>太仓南站总览</template></el-menu-item>
      <el-menu-item index="/analysisParking204"><el-icon><Guide /></el-icon><template #title>204国道服务区</template></el-menu-item>
      <el-menu-item index="/analysisWorkNotice"><el-icon><Notification /></el-icon><template #title>水运公告</template></el-menu-item>
      <el-menu-item index="/analysisLearnDriving"><el-icon><School /></el-icon><template #title>我要学车</template></el-menu-item>
      <el-menu-item index="/analysisRepairCar"><el-icon><SetUp /></el-icon><template #title>我要修车</template></el-menu-item>
      <el-menu-item index="/analysisRentCar"><el-icon><Van /></el-icon><template #title>我要租车</template></el-menu-item>
      <el-menu-item index="/analysisEmergencyPhone"><el-icon><Phone /></el-icon><template #title>应急电话查询</template></el-menu-item>
      <el-menu-item index="/analysisLostProperty"><el-icon><Bell /></el-icon><template #title>失物招领公示</template></el-menu-item>
    </el-sub-menu>

    <el-sub-menu v-if="canSee(['operator', 'admin'])" index="/civilTravel">
      <template #title>
        <el-icon><Bicycle /></el-icon>
        <span>民生出行</span>
      </template>
      <el-menu-item index="/learnDriving">
        <el-icon><School /></el-icon>
        <template #title>我要学车</template>
      </el-menu-item>
      <el-menu-item index="/repairCar">
        <el-icon><SetUp /></el-icon>
        <template #title>我要修车</template>
      </el-menu-item>
      <el-menu-item index="/rentCar">
        <el-icon><Van /></el-icon>
        <template #title>我要租车</template>
      </el-menu-item>
    </el-sub-menu>

    <el-sub-menu v-if="canSee(['operator', 'admin'])" index="/emergency">
      <template #title>
        <el-icon><FirstAidKit /></el-icon>
        <span>紧急救助</span>
      </template>
      <el-menu-item index="/emergencyPhone">
        <el-icon><Phone /></el-icon>
        <template #title>应急电话管理</template>
      </el-menu-item>
      <el-menu-item index="/foundNotice">
        <el-icon><Bell /></el-icon>
        <template #title>失物招领管理</template>
      </el-menu-item>
    </el-sub-menu>

    <el-sub-menu v-if="canSee(['admin'])" class="light-submenu" index="/systemManagement">
      <template #title>
        <el-icon><Setting /></el-icon>
        <span>系统管理</span>
      </template>
      <el-menu-item index="/permissionConfig">
        <el-icon><User /></el-icon>
        <template #title>配置权限</template>
      </el-menu-item>
      <el-menu-item index="/apiCallStatistics">
        <el-icon><DataLine /></el-icon>
        <template #title>接口调用量</template>
      </el-menu-item>
      <el-menu-item index="/operationLogs">
        <el-icon><Document /></el-icon>
        <template #title>操作日志</template>
      </el-menu-item>
    </el-sub-menu>
  </el-menu>
</template>

<script setup>
import {
  Bell,
  Bicycle,
  DataLine,
  DataAnalysis,
  Document,
  FirstAidKit,
  Guide,
  Location,
  Notification,
  OfficeBuilding,
  Phone,
  School,
  SetUp,
  Setting,
  Ship,
  User,
  Van
} from '@element-plus/icons-vue'
import router from '@/router'
import { useTagStore } from '@/stores/tagList.js'
import { getStoredRole } from '@/utils/permissions.js'

const tagStore = useTagStore()
const role = getStoredRole()

defineProps({
  isCollapse: {
    type: Boolean,
    default: false
  }
})

const canSee = allowedRoles => allowedRoles.includes(role)

const changeMenu = menu => {
  const route = router.getRoutes().find(value => value.path === menu)
  if (!route) return
  tagStore.addTagList({
    name: route.path,
    breadcrumbName: route.meta.breadcrumbName
  })
}
</script>

<style scoped>
.el-menu-vertical-demo:not(.el-menu--collapse) {
  width: 180px;
}

.logo-container {
  width: 100%;
  height: 60px;
  overflow: hidden;
}

.logo-icon {
  height: 60px;
  scale: 1.4;
}

:deep(.traffic-submenu .el-menu-item) {
  min-width: 0;
  height: 38px;
  line-height: 38px;
  padding-right: 10px;
}

:deep(.traffic-submenu .el-menu-item .el-icon) {
  margin-right: 7px;
}

:deep(.light-submenu .el-menu-item) {
  background: #f7f9fc;
}

:deep(.light-submenu .el-menu-item:hover),
:deep(.light-submenu .el-menu-item.is-active) {
  background: #edf3fa;
}

.analysis-menu-icon {
  display: inline-flex;
  width: 18px;
  height: 18px;
  margin-right: 8px;
  color: #31445d;
}

.analysis-menu-icon svg {
  width: 100%;
  height: 100%;
  overflow: visible;
}

.analysis-menu-icon rect {
  fill: #eaf0f7;
  stroke: currentColor;
  stroke-width: 1.6;
}

.analysis-menu-icon path {
  fill: none;
  stroke: currentColor;
  stroke-linecap: round;
  stroke-linejoin: round;
  stroke-width: 1.8;
}

.analysis-menu-icon circle {
  fill: currentColor;
}
</style>
