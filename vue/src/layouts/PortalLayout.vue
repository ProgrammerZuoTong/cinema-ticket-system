<template>
  <div class="portal-layout">
    <header class="portal-nav">
      <div class="container nav-inner">
        <router-link to="/" class="brand">
          <img class="brand-logo" src="/gy-logo.svg" alt="" />
          <span class="brand-name">光屿电影</span>
          <span class="brand-en">GUANGYU</span>
        </router-link>

        <button
          type="button"
          class="city-switch"
          :title="`当前城市：${region.cityName}，点击切换城市与地区`"
          @click="cityPickerOpen = true"
        >
          <el-icon class="city-pin"><Location /></el-icon>
          <span class="city-name">{{ region.cityName }}</span>
          <el-icon class="city-arrow"><ArrowDown /></el-icon>
        </button>

        <nav class="nav-links">
          <router-link to="/" class="nav-link" :class="{ active: route.path === '/' }">首页</router-link>
          <router-link to="/movies" class="nav-link" :class="{ active: route.path.startsWith('/movies') }">全部电影</router-link>
          <router-link to="/cinemas" class="nav-link" :class="{ active: route.path === '/cinemas' }">影院</router-link>
          <router-link to="/boards" class="nav-link" :class="{ active: route.path === '/boards' }">榜单</router-link>
          <router-link to="/my/orders" class="nav-link" :class="{ active: route.path.startsWith('/my/orders') || route.path.startsWith('/pay') }">我的票夹</router-link>
          <router-link to="/my/comments" class="nav-link" :class="{ active: route.path.startsWith('/my/comments') }">我的影评</router-link>
        </nav>

        <div class="nav-right">
          <template v-if="!store.isLogin">
            <router-link :to="{ path: '/login', query: { redirect: route.fullPath } }" class="btn-login">登录</router-link>
            <router-link to="/register" class="btn-register">注册</router-link>
          </template>
          <template v-else>
            <el-dropdown trigger="click" @command="onCommand" popper-class="user-dropdown">
              <div class="user-entry">
                <img class="user-avatar" :src="fileUrl(store.avatar)" @error="onAvatarError" alt="头像" />
                <span class="user-name">{{ store.nickname }}</span>
                <el-icon class="user-arrow"><ArrowDown /></el-icon>
              </div>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="center">
                    <el-icon><User /></el-icon>我的
                  </el-dropdown-item>
                  <el-dropdown-item command="orders">
                    <el-icon><Tickets /></el-icon>我的票夹
                  </el-dropdown-item>
                  <el-dropdown-item command="watchlist">
                    <el-icon><Star /></el-icon>我的想看
                  </el-dropdown-item>
                  <el-dropdown-item command="seen">
                    <el-icon><CircleCheck /></el-icon>我看过的
                  </el-dropdown-item>
                  <el-dropdown-item command="comments">
                    <el-icon><ChatDotRound /></el-icon>我的影评
                  </el-dropdown-item>
                  <el-dropdown-item divided command="profile">
                    <el-icon><Setting /></el-icon>个人设置
                  </el-dropdown-item>
                  <el-dropdown-item command="logout">
                    <el-icon><SwitchButton /></el-icon>退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </div>
      </div>
    </header>

    <main class="portal-main">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>

    <footer class="portal-footer">
      <div class="container">© 2026 光屿电影 GUANGYU CINEMA · 为热爱电影的人而建</div>
    </footer>

    <CityPickerDialog v-model="cityPickerOpen" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown, ChatDotRound, CircleCheck, Location, Setting, Star, SwitchButton, Tickets, User } from '@element-plus/icons-vue'
import { useUserStore } from '../stores/useUserStore'
import { useRegionStore } from '../stores/useRegionStore'
import { fileUrl, DEFAULT_AVATAR } from '../utils/fileUrl'
import CityPickerDialog from '../components/common/CityPickerDialog.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const region = useRegionStore()
const cityPickerOpen = ref(false)

onMounted(() => {
  region.init()
})

function onCommand(cmd) {
  if (cmd === 'center') router.push('/my')
  else if (cmd === 'profile') router.push('/profile')
  else if (cmd === 'orders') router.push('/my/orders')
  else if (cmd === 'watchlist') router.push('/my/watchlist')
  else if (cmd === 'seen') router.push({ path: '/my/watchlist', query: { type: 2 } })
  else if (cmd === 'comments') router.push('/my/comments')
  else if (cmd === 'logout') {
    store.logout()
    ElMessage.success('已退出登录')
    router.push('/')
  }
}

function onAvatarError(e) {
  e.target.src = DEFAULT_AVATAR
}
</script>

<style scoped>
.portal-layout {
  position: relative;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: transparent;
}

.portal-layout::before,
.portal-layout::after {
  content: '';
  position: fixed;
  z-index: 0;
  border-radius: 50%;
  pointer-events: none;
  filter: blur(72px);
}

.portal-layout::before {
  width: 460px;
  height: 460px;
  left: -170px;
  top: 120px;
  background: radial-gradient(circle, rgba(168, 220, 247, 0.55) 0%, rgba(214, 241, 253, 0.2) 55%, transparent 72%);
}

.portal-layout::after {
  width: 420px;
  height: 420px;
  right: -150px;
  top: 360px;
  background: radial-gradient(circle, rgba(255, 226, 178, 0.42) 0%, rgba(255, 244, 225, 0.16) 55%, transparent 72%);
}

.portal-nav {
  position: sticky;
  top: 0;
  z-index: 100;
  height: 74px;
  background: rgba(255, 255, 255, 0.78);
  backdrop-filter: blur(20px) saturate(1.25);
  -webkit-backdrop-filter: blur(20px) saturate(1.25);
  border-bottom: 1px solid rgba(196, 229, 247, 0.65);
  box-shadow: 0 8px 28px rgba(101, 156, 194, 0.08);
}

.nav-inner {
  height: 74px;
  display: flex;
  align-items: center;
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  flex-shrink: 0;
}

.brand-logo {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  box-shadow: 0 8px 20px rgba(102, 179, 221, 0.32);
}

.brand-name {
  font-family: var(--font-serif);
  font-size: 21px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 1.6px;
}

.brand-en {
  font-size: 9.5px;
  letter-spacing: 2.6px;
  color: var(--sky-600);
  opacity: 0.72;
  margin-left: -2px;
  padding-top: 7px;
}

.city-switch {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 34px;
  margin-left: 22px;
  padding: 0 11px 0 9px;
  border-radius: 999px;
  border: 1px solid rgba(190, 226, 244, 0.9);
  background: rgba(244, 252, 255, 0.9);
  color: var(--text-1);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  flex-shrink: 0;
  transition: all 0.2s ease;
}

.city-switch:hover {
  color: var(--brand-dark);
  border-color: #9fd5f2;
  background: #fff;
  box-shadow: 0 5px 14px rgba(102, 179, 221, 0.16);
}

.city-pin {
  font-size: 13px;
  color: var(--brand);
}

.city-arrow {
  font-size: 11px;
  color: var(--text-4);
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: 18px;
  height: 74px;
}

.nav-link {
  position: relative;
  display: inline-flex;
  align-items: center;
  height: 38px;
  padding: 0 17px;
  border-radius: 999px;
  font-size: 14.5px;
  color: var(--text-2);
  letter-spacing: 0.3px;
  transition: color 0.2s ease, background 0.2s ease, box-shadow 0.2s ease;
}

.nav-link:hover {
  color: var(--brand-dark);
  background: rgba(234, 247, 255, 0.85);
}

.nav-link.active {
  color: var(--brand-dark);
  font-weight: 600;
  background: linear-gradient(135deg, #eaf8ff 0%, #dff2fd 100%);
  box-shadow: inset 0 0 0 1px rgba(160, 214, 244, 0.55), 0 4px 12px rgba(102, 179, 221, 0.12);
}

.nav-link.active::after {
  content: none;
}

.nav-right {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
}

.btn-login {
  height: 38px;
  padding: 0 20px;
  border-radius: 999px;
  border: 1px solid rgba(158, 211, 241, 0.7);
  background: rgba(255, 255, 255, 0.86);
  color: var(--ink);
  font-size: 13.5px;
  font-weight: 500;
  display: inline-flex;
  align-items: center;
  transition: all 0.2s ease;
}

.btn-login:hover {
  color: var(--brand-dark);
  border-color: #9fd5f2;
  background: var(--brand-soft);
  box-shadow: 0 4px 12px rgba(102, 179, 221, 0.14);
}

.btn-register {
  height: 38px;
  padding: 0 22px;
  border-radius: 999px;
  background: linear-gradient(135deg, #82c9ec 0%, #66b3dd 55%, #5aa8d6 100%);
  color: #fff;
  font-size: 13.5px;
  font-weight: 600;
  letter-spacing: 0.3px;
  display: inline-flex;
  align-items: center;
  box-shadow: 0 8px 18px rgba(102, 179, 221, 0.3);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.btn-register:hover {
  transform: translateY(-1px);
  box-shadow: 0 10px 22px rgba(102, 179, 221, 0.4);
}

.user-entry {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: var(--ink);
  outline: none;
  padding: 4px 12px 4px 5px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.75);
  border: 1px solid rgba(200, 231, 248, 0.8);
  transition: all 0.2s ease;
}

.user-entry:hover {
  background: #fff;
  border-color: #b7e0f5;
  box-shadow: 0 4px 14px rgba(102, 179, 221, 0.15);
}

.user-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  object-fit: cover;
  border: 2px solid #ffffff;
  background: #e7f5fd;
  box-shadow: 0 2px 8px rgba(102, 179, 221, 0.2);
}

.user-name {
  font-size: 13.5px;
  color: var(--text-1);
  max-width: 110px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-arrow {
  font-size: 12px;
  color: var(--text-4);
}

.portal-main {
  position: relative;
  z-index: 1;
  flex: 1;
  min-height: calc(100vh - 74px - 88px);
}

.portal-footer {
  position: relative;
  z-index: 1;
  margin-top: 64px;
  padding: 30px 0 36px;
  text-align: center;
  color: var(--text-3);
  font-size: 12px;
  letter-spacing: 0.5px;
  background: linear-gradient(180deg, rgba(234, 247, 255, 0) 0%, rgba(226, 244, 254, 0.78) 100%);
}

.portal-footer::before {
  content: '';
  display: block;
  width: 96px;
  height: 2px;
  margin: 0 auto 16px;
  border-radius: 999px;
  background: linear-gradient(90deg, transparent, #9fd5f2, transparent);
}

.portal-footer .container {
  font-family: var(--font-sans);
}

@media (max-width: 1080px) {
  .nav-links { margin-left: 10px; gap: 2px; }
  .nav-link { padding: 0 11px; font-size: 13.5px; }
  .city-switch { margin-left: 10px; }
}

@media (max-width: 720px) {
  .portal-nav { height: auto; }
  .city-switch {
    margin-left: 8px;
    height: 29px;
    padding: 0 8px 0 6px;
    font-size: 12px;
  }
  .city-pin { font-size: 12px; }
  .nav-inner {
    height: auto;
    flex-wrap: wrap;
    padding: 9px 0 7px;
    row-gap: 4px;
  }
  .brand { gap: 7px; }
  .brand-logo { width: 30px; height: 30px; border-radius: 9px; }
  .brand-name { font-size: 16.5px; letter-spacing: 1px; white-space: nowrap; }
  .brand-en { display: none; }
  .nav-right { gap: 6px; margin-left: auto; flex-shrink: 0; }
  .nav-links {
    order: 3;
    flex: 0 0 100%;
    margin-left: 0;
    gap: 2px;
    height: 34px;
    overflow-x: auto;
    scrollbar-width: none;
    justify-content: flex-start;
  }
  .nav-links::-webkit-scrollbar { display: none; }
  .nav-link { font-size: 12px; height: 32px; padding: 0 10px; white-space: nowrap; flex-shrink: 0; }
  .btn-login, .btn-register { height: 32px; padding: 0 12px; font-size: 12px; }
  .user-name, .user-arrow { display: none; }
  .user-entry { padding: 3px; }
  .user-avatar { width: 28px; height: 28px; }
  .portal-main { min-height: calc(100vh - 92px - 70px); }
  .portal-footer { margin-top: 38px; padding: 22px 0 26px; }
}
</style>

<style>
.user-dropdown .el-dropdown-menu__item {
  font-size: 13px;
  padding: 8px 16px;
}
.user-dropdown .el-dropdown-menu__item .el-icon {
  margin-right: 6px;
}

</style>
