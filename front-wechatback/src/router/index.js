import { createRouter, createWebHistory } from 'vue-router'
import Layout from '../layout/index.vue'
import { canAccess, clearSession, getDefaultPath, loadCurrentUser } from '@/utils/permissions.js'

const dashboardRoutes = [
  {
    path: 'workNotice',
    name: 'workNotice',
    component: () => import('@/views/Dashboard/workNotice.vue'),
    meta: { breadcrumbName: '作业公告', roles: ['water', 'admin'] }
  },
  {
    path: 'trafficParking204',
    name: 'trafficParking204',
    component: () => import('@/views/Dashboard/trafficSourceDashboard.vue'),
    props: { sourceKey: 'parking204', title: '204国道服务区车位看板' },
    meta: { breadcrumbName: '204国道服务区', roles: ['operator', 'admin'] }
  },
  {
    path: 'trafficTaicangSouth',
    name: 'trafficTaicangSouth',
    component: () => import('@/views/Dashboard/trafficSourceDashboard.vue'),
    props: { sourceKey: 'taicangSouth', title: '太仓南站车位看板' },
    meta: { breadcrumbName: '太仓南站', roles: ['operator', 'admin'] }
  },
  {
    path: 'trafficTaicang',
    name: 'trafficTaicang',
    component: () => import('@/views/Dashboard/trafficSourceDashboard.vue'),
    props: { sourceKey: 'taicang', title: '太仓站车位看板' },
    meta: { breadcrumbName: '太仓站', roles: ['operator', 'admin'] }
  },
  {
    path: 'trafficDashboard',
    redirect: '/trafficParking204',
    meta: { roles: ['operator', 'admin'] }
  },
  {
    path: 'analysisTaicangStation',
    name: 'analysisTaicangStation',
    component: () => import('@/views/Dashboard/pageViewAnalysis.vue'),
    props: { pageKey: 'taicangStation', title: '太仓站总览' },
    meta: { breadcrumbName: '太仓站总览数据分析', roles: ['operator', 'admin'] }
  },
  {
    path: 'analysisTaicangSouthStation',
    name: 'analysisTaicangSouthStation',
    component: () => import('@/views/Dashboard/pageViewAnalysis.vue'),
    props: { pageKey: 'taicangSouthStation', title: '太仓南站总览' },
    meta: { breadcrumbName: '太仓南站总览数据分析', roles: ['operator', 'admin'] }
  },
  {
    path: 'analysisParking204',
    name: 'analysisParking204',
    component: () => import('@/views/Dashboard/pageViewAnalysis.vue'),
    props: { pageKey: 'parking204', title: '204国道服务区' },
    meta: { breadcrumbName: '204国道服务区数据分析', roles: ['operator', 'admin'] }
  },
  {
    path: 'analysisWorkNotice',
    name: 'analysisWorkNotice',
    component: () => import('@/views/Dashboard/pageViewAnalysis.vue'),
    props: { pageKey: 'workNotice', title: '水运公告' },
    meta: { breadcrumbName: '水运公告数据分析', roles: ['operator', 'admin'] }
  },
  {
    path: 'analysisLearnDriving',
    name: 'analysisLearnDriving',
    component: () => import('@/views/Dashboard/pageViewAnalysis.vue'),
    props: { pageKey: 'learnDriving', title: '我要学车' },
    meta: { breadcrumbName: '我要学车数据分析', roles: ['operator', 'admin'] }
  },
  {
    path: 'analysisRepairCar',
    name: 'analysisRepairCar',
    component: () => import('@/views/Dashboard/pageViewAnalysis.vue'),
    props: { pageKey: 'repairCar', title: '我要修车' },
    meta: { breadcrumbName: '我要修车数据分析', roles: ['operator', 'admin'] }
  },
  {
    path: 'analysisRentCar',
    name: 'analysisRentCar',
    component: () => import('@/views/Dashboard/pageViewAnalysis.vue'),
    props: { pageKey: 'rentCar', title: '我要租车' },
    meta: { breadcrumbName: '我要租车数据分析', roles: ['operator', 'admin'] }
  },
  {
    path: 'analysisEmergencyPhone',
    name: 'analysisEmergencyPhone',
    component: () => import('@/views/Dashboard/pageViewAnalysis.vue'),
    props: { pageKey: 'emergencyPhone', title: '应急电话查询' },
    meta: { breadcrumbName: '应急电话查询数据分析', roles: ['operator', 'admin'] }
  },
  {
    path: 'analysisLostProperty',
    name: 'analysisLostProperty',
    component: () => import('@/views/Dashboard/pageViewAnalysis.vue'),
    props: { pageKey: 'lostProperty', title: '失物招领公示' },
    meta: { breadcrumbName: '失物招领公示数据分析', roles: ['operator', 'admin'] }
  },
  {
    path: 'learnDriving',
    name: 'learnDriving',
    component: () => import('@/views/Dashboard/learnDriving.vue'),
    meta: { breadcrumbName: '我要学车', roles: ['operator', 'admin'] }
  },
  {
    path: 'repairCar',
    name: 'repairCar',
    component: () => import('@/views/Dashboard/repairCar.vue'),
    meta: { breadcrumbName: '我要修车', roles: ['operator', 'admin'] }
  },
  {
    path: 'rentCar',
    name: 'rentCar',
    component: () => import('@/views/Dashboard/rentCar.vue'),
    meta: { breadcrumbName: '我要租车', roles: ['operator', 'admin'] }
  },
  {
    path: 'emergencyPhone',
    name: 'emergencyPhone',
    component: () => import('@/views/Dashboard/emergencyPhone.vue'),
    meta: { breadcrumbName: '应急电话管理', roles: ['operator', 'admin'] }
  },
  {
    path: 'foundNotice',
    name: 'foundNotice',
    component: () => import('@/views/Dashboard/foundNotice.vue'),
    meta: { breadcrumbName: '失物招领管理', roles: ['operator', 'admin'] }
  },
  {
    path: 'permissionConfig',
    name: 'permissionConfig',
    component: () => import('@/views/Dashboard/permissionConfig.vue'),
    meta: { breadcrumbName: '配置权限', roles: ['admin'] }
  },
  {
    path: 'apiCallStatistics',
    name: 'apiCallStatistics',
    component: () => import('@/views/Dashboard/apiCallStatistics.vue'),
    meta: { breadcrumbName: '接口调用量', roles: ['admin'] }
  },
  {
    path: 'operationLogs',
    name: 'operationLogs',
    component: () => import('@/views/Dashboard/operationLogs.vue'),
    meta: { breadcrumbName: '操作日志', roles: ['admin'] }
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/Login/index.vue')
    },
    {
      path: '/',
      component: Layout,
      redirect: '/trafficParking204',
      children: dashboardRoutes
    }
  ]
})

router.beforeEach(async (to, from, next) => {
  const token = localStorage.getItem('token')
  if (!token) {
    next(to.path === '/login' ? undefined : '/login')
    return
  }

  try {
    const user = await loadCurrentUser()
    if (to.path === '/login') {
      next(getDefaultPath(user.role))
      return
    }
    if (!canAccess(to.meta.roles, user.role)) {
      next(getDefaultPath(user.role))
      return
    }
    next()
  } catch {
    clearSession()
    next('/login')
  }
})

export default router
