import Vue from 'vue'
import VueRouter from 'vue-router'

Vue.use(VueRouter)

// 路由配置
const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', hidden: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/register/index.vue'),
    meta: { title: '注册', hidden: true }
  },
  {
    path: '/',
    component: () => import('@/layout/index.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '首页', icon: 'el-icon-s-home' }
      }
    ]
  },
  {
    path: '/user',
    component: () => import('@/layout/index.vue'),
    meta: { title: '用户中心', icon: 'el-icon-user' },
    children: [
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/profile/index.vue'),
        meta: { title: '个人中心', icon: 'el-icon-user-solid' }
      },
      {
        path: 'apikeys',
        name: 'ApiKeys',
        component: () => import('@/views/apikey/index.vue'),
        meta: { title: 'API Key', icon: 'el-icon-key' }
      },
      {
        path: 'wallet',
        name: 'Wallet',
        component: () => import('@/views/wallet/index.vue'),
        meta: { title: '我的钱包', icon: 'el-icon-wallet' }
      },
      {
        path: 'api-test',
        name: 'ApiTest',
        component: () => import('@/views/api-test/index.vue'),
        meta: { title: 'API 调试', icon: 'el-icon-s-promotion' }
      }
    ]
  },
  {
    path: '/ai',
    component: () => import('@/layout/index.vue'),
    redirect: '/ai/chat',
    meta: { title: 'AI服务', icon: 'el-icon-cpu' },
    children: [
      {
        path: 'chat',
        name: 'AiChat',
        component: () => import('@/views/ai/chat/index.vue'),
        meta: { title: 'AI对话', icon: 'el-icon-chat-dot-round' }
      },
      {
        path: 'models',
        name: 'ModelSquare',
        component: () => import('@/views/models/index.vue'),
        meta: { title: '模型广场', icon: 'el-icon-s-grid' }
      },
      {
        path: 'model',
        name: 'AiModel',
        component: () => import('@/views/ai/model/index.vue'),
        meta: { title: '模型管理', icon: 'el-icon-setting', admin: true }
      },
      {
        path: 'log',
        name: 'AiLog',
        component: () => import('@/views/ai/log/index.vue'),
        meta: { title: '调用日志', icon: 'el-icon-document', admin: true }
      },
      {
        path: 'plan',
        name: 'AiPlan',
        component: () => import('@/views/ai/plan/index.vue'),
        meta: { title: '套餐管理', icon: 'el-icon-s-goods' }
      },
      {
        path: 'usage',
        name: 'AiUsage',
        component: () => import('@/views/usage/index.vue'),
        meta: { title: '用量统计', icon: 'el-icon-s-data' }
      },
      {
        path: 'history',
        name: 'AiHistory',
        component: () => import('@/views/ai/history/index.vue'),
        meta: { title: '对话历史', icon: 'el-icon-time' }
      }
    ]
  },
  {
    path: '/docs',
    component: () => import('@/layout/index.vue'),
    children: [
      {
        path: '',
        name: 'DeveloperDocs',
        component: () => import('@/views/docs/index.vue'),
        meta: { title: '开发者文档', icon: 'el-icon-document' }
      }
    ]
  },
  {
    path: '*',
    redirect: '/dashboard'
  }
]

const router = new VueRouter({
  mode: 'history',
  base: '/',
  routes
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')

  // 无token → 强制跳转 /login
  if (!token) {
    if (to.path === '/login' || to.path === '/register') {
      next()
    } else {
      next('/login')
    }
    return
  }

  // 有token访问 /login 或 /register → 自动跳转 /layout
  if (to.path === '/login' || to.path === '/register') {
    next('/')
    return
  }

  // 检查管理员权限
  if (to.meta && to.meta.admin) {
    const roles = JSON.parse(localStorage.getItem('roles') || '[]')
    if (!roles.includes('admin')) {
      next('/dashboard')
      return
    }
  }

  next()
})

export default router
