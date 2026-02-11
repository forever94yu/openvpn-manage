/**
 * 路由配置：管理页面路由规则。
 */
import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

// 前端路由表配置。
const routes = [
  { path: '/login', name: 'login', component: () => import('../views/LoginView.vue') },
  {
    path: '/',
    component: () => import('../views/LayoutView.vue'),
    children: [
      { path: '', redirect: '/dashboard' },
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/DashboardView.vue') },
      { path: 'users', name: 'users', component: () => import('../views/UsersView.vue') },
      { path: 'create-user', name: 'create-user', component: () => import('../views/UserCreateView.vue') },
      { path: 'download-records', name: 'download-records', component: () => import('../views/DownloadRecordsView.vue') },
      { path: 'audit', name: 'audit', component: () => import('../views/AuditView.vue') },
      { path: 'account', name: 'account', component: () => import('../views/AccountView.vue') }
    ]
  }
]

// 初始化核心对象。
const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, _from, next) => {
  const auth = useAuthStore()
  if (to.path === '/login') {
    next()
    return
  }
  if (!auth.isAuthed) {
    next('/login')
    return
  }
  next()
})

export default router
