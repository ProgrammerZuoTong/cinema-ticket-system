<template>
  <div class="admin-layout" :class="{ collapsed: isCollapse }">
    <aside class="admin-sidebar">
      <div class="side-logo">
        <img class="logo-badge" src="/gy-logo.svg" alt="" />
        <span v-show="!isCollapse" class="logo-text">光屿管理台</span>
      </div>
      <ul class="side-menu">
        <li
          v-for="item in menus"
          :key="item.key"
          class="side-item"
          :class="{ active: activeMenu === item.key }"
          :title="item.title"
          role="button"
          tabindex="0"
          @click="go(item.path)"
          @keydown.enter="go(item.path)"
          @keydown.space.prevent="go(item.path)"
        >
          <el-icon class="side-icon"><component :is="item.icon" /></el-icon>
          <span v-show="!isCollapse" class="side-text">{{ item.title }}</span>
        </li>
      </ul>
    </aside>

    <div class="admin-main">
      <header class="admin-topbar">
        <button
          type="button"
          class="collapse-btn"
          :aria-label="isCollapse ? '展开侧栏' : '折叠侧栏'"
          @click="isCollapse = !isCollapse"
        >
          <el-icon>
            <Fold v-if="!isCollapse" />
            <Expand v-else />
          </el-icon>
        </button>
        <div class="breadcrumb">
          <span class="crumb-root" @click="go('/admin/dashboard')">首页</span>
          <span class="crumb-sep">/</span>
          <span class="crumb-current">{{ route.meta.title || '数据看板' }}</span>
        </div>
        <div class="top-right">
          <img class="top-avatar" :src="fileUrl(store.avatar)" @error="onAvatarError" alt="头像" />
          <span class="top-name">{{ store.nickname }}</span>
          <button type="button" class="logout-btn" title="退出登录" @click="onLogout">
            <el-icon><SwitchButton /></el-icon>退出
          </button>
        </div>
      </header>
      <section class="admin-content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Avatar,
  Calendar,
  ChatDotSquare,
  DataBoard,
  Document,
  Expand,
  Film,
  Fold,
  Grid,
  Location,
  MapLocation,
  OfficeBuilding,
  PriceTag,
  SwitchButton,
  Ticket,
  Tickets,
  User
} from '@element-plus/icons-vue'
import { useUserStore } from '../stores/useUserStore'
import { fileUrl, DEFAULT_AVATAR } from '../utils/fileUrl'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const isCollapse = ref(false)

function onAvatarError(e) {
  e.target.src = DEFAULT_AVATAR
}

function onLogout() {
  store.logout()
  ElMessage.success('已退出登录')
  router.replace('/login')
}

const menus = [
  { key: 'dashboard', title: '数据看板', path: '/admin/dashboard', icon: DataBoard },
  { key: 'movies', title: '电影管理', path: '/admin/movies', icon: Film },
  { key: 'categories', title: '分类管理', path: '/admin/categories', icon: Grid },
  { key: 'cities', title: '城市管理', path: '/admin/cities', icon: MapLocation },
  { key: 'venues', title: '门店管理', path: '/admin/venues', icon: Location },
  { key: 'halls', title: '影厅管理', path: '/admin/halls', icon: OfficeBuilding },
  { key: 'schedules', title: '排片管理', path: '/admin/schedules', icon: Calendar },
  { key: 'orders', title: '订单管理', path: '/admin/orders', icon: Tickets },
  { key: 'users', title: '用户管理', path: '/admin/users', icon: User },
  { key: 'comments', title: '评价管理', path: '/admin/comments', icon: ChatDotSquare },
  { key: 'pricing', title: '价格策略', path: '/admin/pricing', icon: PriceTag },
  { key: 'tickets', title: '出票核验', path: '/admin/tickets', icon: Ticket },
  { key: 'audit-logs', title: '操作日志', path: '/admin/audit-logs', icon: Document },
  { key: 'profile', title: '个人中心', path: '/admin/profile', icon: Avatar }
]

const activeMenu = computed(() => {
  const p = route.path
  if (p.startsWith('/admin/venues')) return 'venues'
  if (p.startsWith('/admin/halls')) return 'halls'
  if (p.startsWith('/admin/movies')) return 'movies'
  if (p.startsWith('/admin/categories')) return 'categories'
  if (p.startsWith('/admin/cities')) return 'cities'
  if (p.startsWith('/admin/schedules')) return 'schedules'
  if (p.startsWith('/admin/orders')) return 'orders'
  if (p.startsWith('/admin/users')) return 'users'
  if (p.startsWith('/admin/comments')) return 'comments'
  if (p.startsWith('/admin/pricing')) return 'pricing'
  if (p.startsWith('/admin/tickets')) return 'tickets'
  if (p.startsWith('/admin/audit-logs')) return 'audit-logs'
  if (p.startsWith('/admin/profile')) return 'profile'
  return 'dashboard'
})

function go(path) {
  if (route.path !== path) router.push(path)
}
</script>

<style scoped>
.admin-layout {
  position: relative;
  display: flex;
  min-height: 100vh;
  background: transparent;
}

.admin-layout::before {
  content: '';
  position: fixed;
  right: -140px;
  top: -80px;
  width: 480px;
  height: 480px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 226, 177, 0.4), transparent 68%);
  filter: blur(40px);
  pointer-events: none;
  z-index: 0;
}

.admin-sidebar {
  position: fixed;
  left: 0;
  top: 0;
  bottom: 0;
  width: 224px;
  background: linear-gradient(180deg, rgba(253, 254, 255, 0.96) 0%, rgba(242, 251, 255, 0.95) 58%, rgba(255, 251, 244, 0.96) 100%);
  border-right: 1px solid rgba(202, 231, 247, 0.7);
  box-shadow: 8px 0 30px rgba(98, 151, 187, 0.06);
  backdrop-filter: blur(14px);
  z-index: 20;
  transition: width 0.22s ease;
  overflow-x: hidden;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #cfe6f4 transparent;
}

.admin-layout.collapsed .admin-sidebar {
  width: 72px;
}

.side-logo {
  height: 68px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 18px;
  white-space: nowrap;
}

.logo-badge {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  background: transparent;
  box-shadow: 0 7px 18px rgba(102, 179, 221, 0.3);
  flex-shrink: 0;
}

.logo-text {
  font-family: var(--font-serif);
  color: var(--ink);
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 1.4px;
}

.side-menu {
  margin-top: 8px;
  padding: 0 12px;
  padding-bottom: 18px;
}

.side-item {
  position: relative;
  height: 46px;
  display: flex;
  align-items: center;
  gap: 11px;
  margin-bottom: 4px;
  padding: 0 14px;
  border-radius: 14px;
  color: var(--text-2);
  font-size: 14px;
  cursor: pointer;
  white-space: nowrap;
  transition: color 0.18s ease, background 0.18s ease, box-shadow 0.18s ease;
}

.side-item:hover {
  color: var(--brand-dark);
  background: rgba(255, 255, 255, 0.78);
}

.side-item.active {
  color: var(--brand-dark);
  font-weight: 600;
  background: linear-gradient(135deg, #ffffff 0%, #e6f6fe 100%);
  box-shadow: inset 0 0 0 1px rgba(174, 222, 246, 0.75), 0 8px 18px rgba(102, 179, 221, 0.14);
}

.side-item.active::before {
  content: '';
  position: absolute;
  left: -12px;
  top: 11px;
  bottom: 11px;
  width: 4px;
  border-radius: 0 4px 4px 0;
  background: linear-gradient(180deg, #8ed4f6, #66b3dd);
}

.side-icon {
  font-size: 17px;
  flex-shrink: 0;
}

.admin-layout.collapsed .side-logo {
  padding: 0 19px;
}

.admin-layout.collapsed .side-menu {
  padding: 0 10px;
}

.admin-layout.collapsed .side-item {
  padding: 0 14px;
}

.admin-main {
  position: relative;
  z-index: 1;
  flex: 1;
  margin-left: 224px;
  min-width: 0;
  display: flex;
  flex-direction: column;
  transition: margin-left 0.22s ease;
}

.admin-layout.collapsed .admin-main {
  margin-left: 72px;
}

.admin-topbar {
  height: 64px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(18px) saturate(1.2);
  -webkit-backdrop-filter: blur(18px) saturate(1.2);
  display: flex;
  align-items: center;
  padding: 0 26px;
  gap: 14px;
  position: sticky;
  top: 0;
  z-index: 10;
  border-bottom: 1px solid rgba(202, 231, 247, 0.62);
  box-shadow: 0 6px 22px rgba(98, 151, 187, 0.06);
}

.collapse-btn {
  width: 34px;
  height: 34px;
  border: none;
  background: transparent;
  padding: 0;
  border-radius: 11px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  color: var(--text-2);
  cursor: pointer;
  transition: all 0.18s ease;
}

.collapse-btn:hover {
  color: var(--brand-dark);
  background: var(--brand-soft);
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
}

.crumb-root {
  color: var(--text-3);
  font-weight: 500;
  cursor: pointer;
  transition: color 0.18s;
}

.crumb-root:hover {
  color: var(--brand-dark);
}

.crumb-sep {
  color: #c5d9e6;
}

.crumb-current {
  color: var(--ink);
  font-weight: 600;
}

.top-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 8px;
}

.top-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
  background: #e7f5fd;
  border: 2px solid #ffffff;
  box-shadow: 0 3px 10px rgba(102, 179, 221, 0.22);
}

.top-name {
  font-size: 13px;
  color: var(--text-2);
  max-width: 110px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.logout-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-left: 6px;
  height: 32px;
  padding: 0 13px;
  border: 1px solid #d9ebf6;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.85);
  color: var(--text-2);
  font-size: 12.5px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.logout-btn:hover {
  color: var(--brand-dark);
  border-color: #a9d7ef;
  background: var(--brand-soft);
  box-shadow: 0 4px 12px rgba(102, 179, 221, 0.13);
}

.admin-content {
  padding: 24px 28px 36px;
  flex: 1;
}

@media (max-width: 720px) {
  .admin-sidebar { width: 72px; }
  .admin-main { margin-left: 72px; }
  .side-logo { padding: 0 19px; }
  .side-text, .logo-text { display: none; }
  .side-menu { padding: 0 10px; }
  .side-item { padding: 0 14px; }
  .admin-topbar { padding: 0 14px; }
  .top-name { display: none; }
  .admin-content { padding: 16px 14px 28px; }
}
</style>
