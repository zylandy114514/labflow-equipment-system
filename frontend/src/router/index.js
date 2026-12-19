import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '@/components/MainLayout.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true, title: '登录' }
    },
    {
      path: '/',
      component: MainLayout,
      redirect: '/dashboard',
      children: [
        { path: 'dashboard', component: () => import('@/views/DashboardView.vue'), meta: { title: '工作台' } },
        { path: 'equipment', component: () => import('@/views/EquipmentView.vue'), meta: { title: '设备管理' } },
        { path: 'my-requests', component: () => import('@/views/MyRequestsView.vue'), meta: { title: '我的借用' } },
        { path: 'requests', component: () => import('@/views/AdminRequestsView.vue'), meta: { title: '借用审批', admin: true } }
      ]
    },
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
  ]
})

router.beforeEach((to) => {
  const token = localStorage.getItem('lab_token')
  const user = JSON.parse(localStorage.getItem('lab_user') || 'null')
  document.title = `${to.meta.title || '设备管理'} · LabFlow`
  if (!to.meta.public && !token) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.path === '/login' && token) return '/dashboard'
  if (to.meta.admin && !['ADMIN', 'EQUIPMENT_ADMIN'].includes(user?.role)) return '/dashboard'
  return true
})

export default router
