import { createRouter, createWebHistory } from 'vue-router'
import { authState } from '../stores/auth'
import MainLayout from '../layout/MainLayout.vue'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/LoginView.vue')
  },
  {
    path: '/',
    component: MainLayout,
    children: [
      {
        path: '',
        redirect: () => (authState.user?.role === 'ADMIN' ? '/admin/dashboard' : '/owner/spaces')
      },
      { path: 'admin/dashboard', component: () => import('../views/admin/DashboardView.vue'), meta: { role: 'ADMIN', title: '数据概览' } },
      { path: 'admin/zones', component: () => import('../views/admin/ZonesView.vue'), meta: { role: 'ADMIN', title: '区域管理' } },
      { path: 'admin/spaces', component: () => import('../views/admin/SpacesView.vue'), meta: { role: 'ADMIN', title: '车位管理' } },
      { path: 'admin/users', component: () => import('../views/admin/UsersView.vue'), meta: { role: 'ADMIN', title: '业主管理' } },
      { path: 'admin/vehicles', component: () => import('../views/admin/VehiclesView.vue'), meta: { role: 'ADMIN', title: '车辆管理' } },
      { path: 'admin/applications', component: () => import('../views/admin/ApplicationsView.vue'), meta: { role: 'ADMIN', title: '申请审批' } },
      { path: 'admin/logs', component: () => import('../views/admin/LogsView.vue'), meta: { role: 'ADMIN', title: '变更日志' } },
      { path: 'owner/spaces', component: () => import('../views/owner/MySpacesView.vue'), meta: { role: 'OWNER', title: '我的车位' } },
      { path: 'owner/vehicles', component: () => import('../views/owner/MyVehiclesView.vue'), meta: { role: 'OWNER', title: '我的车辆' } },
      { path: 'owner/available', component: () => import('../views/owner/AvailableSpacesView.vue'), meta: { role: 'OWNER', title: '空闲车位' } },
      { path: 'owner/applications', component: () => import('../views/owner/MyApplicationsView.vue'), meta: { role: 'OWNER', title: '申请中心' } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  if (to.path === '/login') {
    return true
  }
  if (!authState.token || !authState.user) {
    return '/login'
  }
  if (to.meta.role && to.meta.role !== authState.user.role) {
    return authState.user.role === 'ADMIN' ? '/admin/dashboard' : '/owner/spaces'
  }
  return true
})

export default router
