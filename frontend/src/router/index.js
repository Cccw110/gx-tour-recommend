import { createRouter, createWebHashHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/',
    component: () => import('@/layouts/FrontLayout.vue'),
    children: [
      { path: '', name: 'home', component: () => import('@/views/HomeView.vue'), meta: { title: '首页' } },
      { path: 'explore', name: 'explore', component: () => import('@/views/ExploreView.vue'), meta: { title: '探索景点' } },
      { path: 'spot/:id', name: 'spotDetail', component: () => import('@/views/SpotDetailView.vue'), meta: { title: '景点详情' } },
      { path: 'routes', name: 'routes', component: () => import('@/views/RoutesView.vue'), meta: { title: '线路攻略' } },
      { path: 'route/:id', name: 'routeDetail', component: () => import('@/views/RouteDetailView.vue'), meta: { title: '线路详情' } },
      {
        path: 'mine',
        name: 'mine',
        component: () => import('@/views/MineView.vue'),
        meta: { title: '我的行程', requiresAuth: true },
      },
      {
        path: 'plan',
        name: 'plan',
        component: () => import('@/views/PlanView.vue'),
        meta: { title: '行程编排', requiresAuth: true },
      },
    ],
  },
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { title: '登录' } },
  {
    path: '/admin',
    component: () => import('@/views/admin/AdminLayout.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'adminDashboard', component: () => import('@/views/admin/AdminDashboard.vue'), meta: { title: '数据概览' } },
      { path: 'spots', name: 'adminSpots', component: () => import('@/views/admin/AdminSpots.vue'), meta: { title: '景点管理' } },
      { path: 'routes', name: 'adminRoutes', component: () => import('@/views/admin/AdminRoutes.vue'), meta: { title: '线路管理' } },
      { path: 'comments', name: 'adminComments', component: () => import('@/views/admin/AdminComments.vue'), meta: { title: '评论管理' } },
      { path: 'users', name: 'adminUsers', component: () => import('@/views/admin/AdminUsers.vue'), meta: { title: '用户管理' } },
    ],
  },
  { path: '/:pathMatch(.*)*', redirect: '/' },
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach((to) => {
  const userStore = useUserStore()
  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin && !userStore.isAdmin) {
    return { path: '/' }
  }
  document.title = to.meta.title ? `${to.meta.title} · 广西风景导览` : '广西风景导览 · 山水甲天下'
  return true
})

export default router
