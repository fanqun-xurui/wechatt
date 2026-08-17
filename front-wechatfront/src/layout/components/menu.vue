<template>
  <div class="logo-container flex-center">
<!--    <img class="logo-icon" src="../../../../public/img/logo.png" />-->
    <img class="logo-icon" src="../../../public/img/logo.png" />
    <text v-if="!isCollapse">管理平台</text>
  </div>
  <el-menu
    :default-active="$route.path"
    class="el-menu-vertical-demo"
    router
    unique-opened
    :collapse="isCollapse"
    @select="changeMenu"
  >
<!--    <el-menu-item index="/dashboard">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>账号管理</template>-->
<!--    </el-menu-item>-->
<!--    <el-menu-item index="/index1">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>目录管理</template>-->
<!--    </el-menu-item>-->
    <el-menu-item index="/index0">
      <el-icon><Menu /></el-icon>
      <template #title>用户管理</template>
    </el-menu-item>
<!--    <el-menu-item index="/index2">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>监控列表</template>-->
<!--    </el-menu-item>-->
<!--    <el-menu-item index="/index6">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>标签管理</template>-->
<!--    </el-menu-item>-->
<!--    <el-menu-item index="/index3">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>当日在线</template>-->
<!--    </el-menu-item>-->
<!--    <el-menu-item index="/index4">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>统计概览</template>-->
<!--    </el-menu-item>-->
<!--    <el-menu-item index="/index9">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>统计报表</template>-->
<!--    </el-menu-item>-->
<!--    <el-menu-item index="/index51">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>故障查询</template>-->
<!--    </el-menu-item>-->
<!--    <el-menu-item index="/index7">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>故障统计</template>-->
<!--    </el-menu-item>-->
<!--    <el-menu-item index="/index8">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>公开</template>-->
<!--    </el-menu-item>-->
<!--    <el-menu-item index="/dashboard2">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>组织管理</template>-->
<!--    </el-menu-item>-->
<!--    <el-menu-item index="/dashboard3">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>公告管理</template>-->
<!--    </el-menu-item>-->
<!--    <el-menu-item index="/dashboard4">-->
<!--      <el-icon><Menu /></el-icon>-->
<!--      <template #title>合同类型管理</template>-->
<!--    </el-menu-item>-->
<!--    <el-sub-menu v-for="item in routerList" :index="item.path" :key="item.name">-->
<!--      <template #title>-->
<!--        <el-icon>-->
<!--          <component :is="item.meta.icon" />-->
<!--        </el-icon>-->
<!--        <span v-show="!isCollapse">-->
<!--          {{ item.meta.breadcrumbName }}-->
<!--        </span>-->
<!--      </template>-->
<!--      <el-menu-item-->
<!--        v-for="ite in item.children"-->
<!--        :index="item.path+ '/'+ ite.path"-->
<!--        :key="ite.name"-->
<!--        >{{ ite.meta.breadcrumbName }}</el-menu-item-->
<!--      >-->
<!--    </el-sub-menu>-->
  </el-menu>
</template>

  <script setup>
import { Menu } from '@element-plus/icons-vue'
import router from "@/router";
import { useTagStore } from "@/stores/tagList.js";
const tagStore = useTagStore();
const routerOptions = router.getRoutes()

defineProps({
  isCollapse: {
    type: Boolean,
    default: false
  }
})
const changeMenu = (menu) => {
  let obj = routerOptions.find(val => val.path == menu)
  if (!obj) return
  tagStore.addTagList({
  name:obj.path,
  breadcrumbName:obj.meta.breadcrumbName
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
</style>
