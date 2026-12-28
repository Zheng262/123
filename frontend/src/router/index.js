import { createRouter, createWebHashHistory } from 'vue-router'
import Login from '../views/Login.vue'
import Venues from '../views/Venues.vue'
import Bookings from '../views/Bookings.vue'
import AdminBookings from '../views/AdminBookings.vue'
import Users from '../views/Users.vue'
import Roles from '../views/Roles.vue'

const routes = [
  { path: '/', redirect: '/bookings' },
  { path: '/login', component: Login, meta: { public: true, title: '登录' } },
  { path: '/venues', component: Venues, meta: { title: '场地列表' } },
  { path: '/bookings', component: Bookings, meta: { title: '我的预约' } },
  { path: '/admin/bookings', component: AdminBookings, meta: { title: '预约审批', perm: 'booking:view-all' } },
  { path: '/admin/users', component: Users, meta: { title: '用户管理', perm: 'sys:user:list' } },
  { path: '/admin/roles', component: Roles, meta: { title: '角色权限', perm: 'sys:role:list' } }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('venue_token')
  if (!to.meta.public && !token) {
    return '/login'
  }
  if (to.path === '/login' && token) {
    return '/bookings'
  }
  return true
})

export default router
