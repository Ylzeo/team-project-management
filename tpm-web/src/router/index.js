import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { title: '登录', guestOnly: true }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('../views/RegisterView.vue'),
    meta: { title: '注册', guestOnly: true }
  },
  {
    path: '/',
    component: () => import('../layouts/AppLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      { path: '', name: 'dashboard', component: () => import('../views/DashboardView.vue'), meta: { title: '工作台', requiresAuth: true, business: true } },
      { path: 'teams', name: 'teams', component: () => import('../views/TeamsView.vue'), meta: { title: '团队管理', requiresAuth: true, business: true } },
      { path: 'teams/:id', name: 'team-detail', component: () => import('../views/TeamDetailView.vue'), meta: { title: '团队详情', requiresAuth: true, business: true } },
      { path: 'projects', name: 'projects', component: () => import('../views/ProjectsView.vue'), meta: { title: '项目管理', requiresAuth: true, business: true } },
      { path: 'projects/:id', name: 'project-detail', component: () => import('../views/ProjectDetailView.vue'), meta: { title: '项目详情', requiresAuth: true, business: true } },
      { path: 'my-tasks', name: 'my-tasks', component: () => import('../views/MyTasksView.vue'), meta: { title: '我的任务', requiresAuth: true, business: true } },
      { path: 'warnings', name: 'warnings', component: () => import('../views/WarningsView.vue'), meta: { title: '预警中心', requiresAuth: true, business: true } },
      { path: 'profile', name: 'profile', component: () => import('../views/ProfileView.vue'), meta: { title: '个人中心', requiresAuth: true } },
      {
        path: 'admin/users',
        name: 'admin-users',
        component: () => import('../views/AdminUsersView.vue'),
        meta: { title: '账号管理', requiresAuth: true, adminOnly: true }
      },
      {
        path: 'admin/system',
        name: 'admin-system',
        component: () => import('../views/AdminSystemView.vue'),
        meta: { title: '系统监控与配置', requiresAuth: true, adminOnly: true }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  document.title = (to.meta.title ? to.meta.title + ' · ' : '') + '团队项目管理系统'
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.guestOnly && auth.isLoggedIn) {
    return { path: '/' }
  }

  if (to.meta.adminOnly && !auth.isAdmin) {
    ElMessage.warning('该页面仅系统管理员可访问')
    return { path: '/' }
  }

  if (to.meta.business && auth.isAdmin) {
    return { path: '/admin/users' }
  }
  return true
})

export default router
