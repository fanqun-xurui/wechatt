import { createRouter, createWebHistory } from 'vue-router'
import Layout from '../layout/index.vue'
import { trackPublicPageView } from '@/utils/pageAnalytics.js'


const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/index0',
      name: '监控配置',
      component: Layout,
      redirect: '/index0',
      meta: {
        staticRouter: true // 静态路由
      },
      children: [{
        path: 'index0',
        name: 'index0',
        component: () => import('@/views/Dashboard/index0.vue'),
        meta: {
          breadcrumbName: '监控配置',
          icon: 'dashboard',
          staticRouter: true // 静态路由
        }
      }]
    },
    {
      path: '/',
      name: 'login',
      component: () => import('../views/Login/index.vue'),
    },
    {
      path: '/emergencyPhone',
      name: 'emergencyPhone',
      component: () => import('../views/Login/emergencyPhone.vue'),
    },
    {
      path: '/lostProperty',
      name: 'lostProperty',
      component: () => import('../views/Login/lostProperty.vue'),
    },
    {
      path: '/learnDriving',
      name: 'learnDriving',
      component: () => import('../views/Login/learnDriving.vue'),
    },
    {
      path: '/repairCar',
      name: 'repairCar',
      component: () => import('../views/Login/repairCar.vue'),
    },
    {
      path: '/rentCar',
      name: 'rentCar',
      component: () => import('../views/Login/rentCar.vue'),
    },
    {
      path: '/workNotice',
      name: 'workNotice',
      component: () => import('../views/Login/workNotice.vue'),
    },
    {
      path: '/taicangStation',
      name: 'taicangStation',
      component: () => import('../views/Login/taicangStation.vue'),
    },
    {
      path: '/taicangStation2',
      name: 'taicangStation2',
      component: () => import('../views/Login/taicangStation2.vue'),
    },
    {
      path: '/parking204',
      name: 'parking204',
      component: () => import('../views/Login/parking204.vue'),
    }
  ],
})

const publicPageViewKeys = {
  '/taicangStation': 'taicangStation',
  '/taicangStation2': 'taicangSouthStation',
  '/parking204': 'parking204',
  '/workNotice': 'workNotice',
  '/learnDriving': 'learnDriving',
  '/repairCar': 'repairCar',
  '/rentCar': 'rentCar',
  '/emergencyPhone': 'emergencyPhone',
  '/lostProperty': 'lostProperty'
}

router.afterEach(to => {
  const pageKey = publicPageViewKeys[to.path]
  if (pageKey) trackPublicPageView(pageKey)
})

// 验证token
// router.beforeEach(async(to, from, next) => {
//   const token = Cookies.get('token');
//   if(to.path !== '/login' && !token) {
//   //if(to.path !== '/login' && token) {
//     next('/login')
//   }else {
//     const authRouterStore = useAuthRouterStore()
//     let {routerList} = authRouterStore
//     if(!routerList.length) {
//       let dynamicRoutes = await getDynamicRoutes()
//       // 动态添加路由
//       let newRoutes = getAuthRouters(dynamicRoutes)
//       authRouterStore.addRouterList(newRoutes)
//       newRoutes.forEach(val => {
//         router.addRoute(val)
//       })
//       next({ path: to.path })
//
//     }else {
//       next()
//     }
//
//   }
// })
export default router
