import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/useUserStore'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/portal/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/portal/Register.vue'),
    meta: { title: '注册' }
  },
  {
    path: '/forgot-password',
    name: 'ForgotPassword',
    component: () => import('../views/portal/ForgotPassword.vue'),
    meta: { title: '找回密码' }
  },
  {
    path: '/ticket',
    name: 'TicketView',
    component: () => import('../views/portal/TicketView.vue'),
    meta: { title: '电子票' }
  },
  {
    path: '/',
    component: () => import('../layouts/PortalLayout.vue'),
    children: [
      { path: '', name: 'Home', component: () => import('../views/portal/Home.vue'), meta: { title: '首页' } },
      { path: 'movies', name: 'MovieList', component: () => import('../views/portal/MovieList.vue'), meta: { title: '全部电影' } },
      { path: 'movies/:id', name: 'MovieDetail', component: () => import('../views/portal/MovieDetail.vue'), meta: { title: '电影详情' } },
      { path: 'cinemas', name: 'Cinema', component: () => import('../views/portal/GyCinema.vue'), meta: { title: '影院' } },
      { path: 'boards', name: 'Boards', component: () => import('../views/portal/GyBoards.vue'), meta: { title: '榜单' } },
      { path: 'seats/:scheduleId', name: 'SeatSelect', component: () => import('../views/portal/SeatSelect.vue'), meta: { title: '选座购票', requiresAuth: true } },
      { path: 'pay/:orderNo', name: 'Pay', component: () => import('../views/portal/Pay.vue'), meta: { title: '订单支付', requiresAuth: true } },
      { path: 'my', name: 'MyCenter', component: () => import('../views/portal/MyCenter.vue'), meta: { title: '我的', requiresAuth: true } },
      { path: 'my/orders', name: 'MyOrders', component: () => import('../views/portal/MyOrders.vue'), meta: { title: '我的订单', requiresAuth: true } },
      { path: 'my/comments', name: 'MyComments', component: () => import('../views/portal/MyComments.vue'), meta: { title: '我的评价', requiresAuth: true } },
      { path: 'my/watchlist', name: 'MyWatchlist', component: () => import('../views/portal/GyWatchlist.vue'), meta: { title: '我的想看', requiresAuth: true } },
      { path: 'profile', name: 'Profile', component: () => import('../views/portal/Profile.vue'), meta: { title: '个人中心', requiresAuth: true } },
      { path: 'orders', redirect: '/my/orders' },
      { path: 'comments', redirect: '/my/comments' }
    ]
  },
  {
    path: '/admin',
    component: () => import('../layouts/AdminLayout.vue'),
    redirect: '/admin/dashboard',
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      { path: 'dashboard', name: 'AdminDashboard', component: () => import('../views/admin/Dashboard.vue'), meta: { title: '数据看板', requiresAuth: true, requiresAdmin: true } },
      { path: 'movies', name: 'AdminMovies', component: () => import('../views/admin/MovieManage.vue'), meta: { title: '电影管理', requiresAuth: true, requiresAdmin: true } },
      { path: 'categories', name: 'AdminCategories', component: () => import('../views/admin/CategoryManage.vue'), meta: { title: '分类管理', requiresAuth: true, requiresAdmin: true } },
      { path: 'cities', name: 'AdminCities', component: () => import('../views/admin/CityManage.vue'), meta: { title: '城市管理', requiresAuth: true, requiresAdmin: true } },
      { path: 'venues', name: 'AdminVenues', component: () => import('../views/admin/VenueManage.vue'), meta: { title: '门店管理', requiresAuth: true, requiresAdmin: true } },
      { path: 'halls', name: 'AdminHalls', component: () => import('../views/admin/HallManage.vue'), meta: { title: '影厅管理', requiresAuth: true, requiresAdmin: true } },
      { path: 'halls/:id/seats', name: 'AdminSeatConfig', component: () => import('../views/admin/SeatConfig.vue'), meta: { title: '座位配置', requiresAuth: true, requiresAdmin: true } },
      { path: 'schedules', name: 'AdminSchedules', component: () => import('../views/admin/ScheduleManage.vue'), meta: { title: '排片管理', requiresAuth: true, requiresAdmin: true } },
      { path: 'orders', name: 'AdminOrders', component: () => import('../views/admin/OrderManage.vue'), meta: { title: '订单管理', requiresAuth: true, requiresAdmin: true } },
      { path: 'users', name: 'AdminUsers', component: () => import('../views/admin/UserManage.vue'), meta: { title: '用户管理', requiresAuth: true, requiresAdmin: true } },
      { path: 'audit-logs', name: 'AdminAuditLogs', component: () => import('../views/admin/GyAuditLog.vue'), meta: { title: '操作日志', requiresAuth: true, requiresAdmin: true } },
      { path: 'pricing', name: 'AdminPricing', component: () => import('../views/admin/PricingManage.vue'), meta: { title: '价格策略', requiresAuth: true, requiresAdmin: true } },
      { path: 'tickets', name: 'AdminTickets', component: () => import('../views/admin/TicketGate.vue'), meta: { title: '出票核验', requiresAuth: true, requiresAdmin: true } },
      { path: 'comments', name: 'AdminComments', component: () => import('../views/admin/CommentManage.vue'), meta: { title: '评价管理', requiresAuth: true, requiresAdmin: true } },
      { path: 'profile', name: 'AdminProfile', component: () => import('../views/admin/AdminProfile.vue'), meta: { title: '个人中心', requiresAuth: true, requiresAdmin: true } }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('../views/portal/NotFound.vue'),
    meta: { title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    return { top: 0 }
  }
})

router.beforeEach((to) => {
  const store = useUserStore()
  const isAuthPage = to.path === '/login' || to.path === '/register'
  if (isAuthPage && store.isLogin) {
    return store.isAdmin ? '/admin/dashboard' : '/'
  }
  if (to.meta.requiresAuth && !store.isLogin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin && store.user?.role !== 'ADMIN') {
    if (!store.isLogin) {
      return { path: '/login', query: { redirect: to.fullPath } }
    }
    return '/'
  }
  return true
})

router.afterEach((to) => {
  const title = to.meta?.title
  document.title = title ? `${title} - 光屿电影` : '光屿电影'
})

export default router
