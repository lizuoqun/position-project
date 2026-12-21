import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

declare module 'vue-router' {
  interface RouteMeta {
    /** 页面标题（浏览器标题、面包屑） */
    title?: string
    /** 菜单图标（Element Plus 图标组件名） */
    icon?: string
    /** 是否公开页面（无需登录） */
    public?: boolean
    /** 仅超级管理员可访问 */
    adminOnly?: boolean
    /** 内容区是否去掉内边距（地图、大屏等页面） */
    fullBleed?: boolean
  }
}

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', public: true }
  },
  {
    path: '/',
    name: 'Layout',
    component: () => import('@/views/layout/index.vue'),
    redirect: '/home',
    children: [
      {
        path: 'home',
        name: 'Home',
        component: () => import('@/views/home/index.vue'),
        meta: { title: '首页', icon: 'House' }
      },
      {
        path: 'monitor',
        name: 'Monitor',
        component: () => import('@/views/monitor/index.vue'),
        meta: { title: '实时监控', icon: 'Location', fullBleed: true }
      },
      {
        path: 'track',
        name: 'Track',
        component: () => import('@/views/track/index.vue'),
        meta: { title: '轨迹回放', icon: 'Route', fullBleed: true }
      },
      {
        path: 'device',
        name: 'Device',
        component: () => import('@/views/device/index.vue'),
        meta: { title: '设备管理', icon: 'Cpu' }
      },
      {
        path: 'report',
        name: 'DeviceReport',
        component: () => import('@/views/report/index.vue'),
        meta: { title: '模拟上报', icon: 'Promotion' }
      },
      {
        path: 'geofence',
        name: 'Geofence',
        component: () => import('@/views/geofence/index.vue'),
        meta: { title: '围栏管理', icon: 'Aim' }
      },
      {
        path: 'alert',
        name: 'Alert',
        component: () => import('@/views/alert/index.vue'),
        meta: { title: '预警管理', icon: 'Bell' }
      },
      {
        path: 'screen',
        name: 'Screen',
        component: () => import('@/views/screen/index.vue'),
        meta: { title: '数据大屏', icon: 'DataBoard', fullBleed: true }
      },
      {
        path: 'login-log',
        name: 'LoginLog',
        component: () => import('@/views/login-log/index.vue'),
        meta: { title: '登录日志', icon: 'Tickets', adminOnly: true }
      },
      {
        path: 'oper-log',
        name: 'OperLog',
        component: () => import('@/views/oper-log/index.vue'),
        meta: { title: '操作日志', icon: 'Document', adminOnly: true }
      },
      {
        path: 'system/user',
        name: 'SysUser',
        component: () => import('@/views/system/user/index.vue'),
        meta: { title: '用户管理', icon: 'User', adminOnly: true }
      },
      {
        path: 'system/role',
        name: 'SysRole',
        component: () => import('@/views/system/role/index.vue'),
        meta: { title: '角色管理', icon: 'UserFilled', adminOnly: true }
      },
      {
        path: 'system/permission',
        name: 'SysPermission',
        component: () => import('@/views/system/permission/index.vue'),
        meta: { title: '权限管理', icon: 'Lock', adminOnly: true }
      },
      {
        path: 'system/dict',
        name: 'SysDict',
        component: () => import('@/views/system/dict/index.vue'),
        meta: { title: '字典管理', icon: 'Collection', adminOnly: true }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/home'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：未登录跳转登录页；token 校验与 KICKED_OUT 处理由 axios 拦截器负责
const readCachedAdmin = (): boolean => {
  try {
    const info = JSON.parse(localStorage.getItem('userInfo') || '{}')
    return info.admin === true
  } catch {
    return false
  }
}

router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('token')
  if (!to.meta.public && !token) {
    next({ name: 'Login' })
  } else if (to.name === 'Login' && token) {
    // 已登录时访问登录页，直接进入主页面
    next({ name: 'Home' })
  } else if (to.meta.adminOnly && !readCachedAdmin()) {
    // 普通用户无权访问系统管理 / 系统日志页面
    next({ name: 'Home' })
  } else {
    next()
  }
})

// 同步浏览器标题
router.afterEach(to => {
  const title = to.meta.title
  document.title = title ? `${title} - 设备位置实时监控平台` : '设备位置实时监控平台'
})

export default router
