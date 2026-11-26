/**
 * 路由（文档 12.3）：有 token 才进业务页；meta.roles 声明角色；
 * 游客可浏览词书（#7-#9 鉴权为"否"）。
 */
import { createRouter, createWebHistory } from 'vue-router'
import { getToken, getUser } from '@/utils/auth'

const routes = [
  {
    path: '/',
    component: () => import('@/layouts/DefaultLayout.vue'),
    children: [
      { path: '', redirect: '/today' },
      // ---- 游客可访问 ----
      { path: 'books', name: 'books', component: () => import('@/views/book/BookListView.vue'), meta: { public: true } },
      { path: 'books/:id', name: 'book-detail', component: () => import('@/views/book/BookDetailView.vue'), meta: { public: true } },
      // ---- 需登录 ----
      { path: 'today', name: 'today', component: () => import('@/views/study/TodayView.vue') },
      { path: 'study/:mode(new|review|random)', name: 'study', component: () => import('@/views/study/StudySessionView.vue') },
      { path: 'quiz', name: 'quiz', component: () => import('@/views/study/QuizView.vue') },
      { path: 'review', name: 'review', component: () => import('@/views/review/ReviewQueueView.vue') },
      { path: 'notebook', name: 'notebook', component: () => import('@/views/notebook/NotebookView.vue') },
      { path: 'stats', name: 'stats', component: () => import('@/views/stats/StatsView.vue') },
      { path: 'rank', name: 'rank', component: () => import('@/views/rank/RankView.vue') },
      { path: 'profile', name: 'profile', component: () => import('@/views/profile/ProfileView.vue') },
    ],
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { roles: ['ADMIN'] },
    children: [
      { path: '', redirect: '/admin/overview' },
      { path: 'overview', name: 'admin-overview', component: () => import('@/views/admin/SystemView.vue') },
      { path: 'books', name: 'admin-books', component: () => import('@/views/admin/BookManageView.vue') },
      { path: 'import', name: 'admin-import', component: () => import('@/views/admin/ImportView.vue') },
      { path: 'users', name: 'admin-users', component: () => import('@/views/admin/UserManageView.vue') },
      { path: 'logs', name: 'admin-logs', component: () => import('@/views/admin/LogView.vue') },
    ],
  },
  { path: '/login', name: 'login', component: () => import('@/views/auth/LoginView.vue'), meta: { public: true } },
  { path: '/register', name: 'register', component: () => import('@/views/auth/RegisterView.vue'), meta: { public: true } },
  { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFoundView.vue'), meta: { public: true } },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach((to) => {
  const authed = !!getToken()
  if (to.meta.public) {
    // 已登录不该再看到登录/注册页
    if (authed && (to.name === 'login' || to.name === 'register')) return { path: '/today' }
    return true
  }
  if (!authed) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.roles) {
    const role = getUser()?.role
    if (!to.meta.roles.includes(role)) return { path: '/today' }
  }
  return true
})

export default router
