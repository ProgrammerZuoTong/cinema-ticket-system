<template>
  <div class="auth-page">
    <div class="auth-orb orb-one"></div>
    <div class="auth-orb orb-two"></div>
    <div class="auth-card">
      <aside class="auth-visual">
        <div class="visual-brand">
          <img class="visual-logo" src="/gy-logo.svg" alt="光屿电影" />
          <div class="visual-brand-text">
            <strong>光屿电影</strong>
            <span>GUANGYU CINEMA</span>
          </div>
        </div>
        <div class="visual-copy">
          <p class="visual-kicker">LIGHT ISLAND · CINEMA</p>
          <h2>光落成屿<br />好戏开场</h2>
          <p class="visual-desc">在浅蓝色的海风里，挑一部想看的电影，<br />选一个喜欢的位置。</p>
        </div>
        <div class="visual-wave" aria-hidden="true">
          <span class="wave-sun"></span>
          <span class="wave-island"></span>
          <span class="wave-line line-a"></span>
          <span class="wave-line line-b"></span>
        </div>
        <ul class="visual-points">
          <li>在线选座</li>
          <li>想看片单</li>
          <li>散场影评</li>
        </ul>
      </aside>

      <section class="auth-panel">
        <div class="auth-mobile-brand">
          <img src="/gy-logo.svg" alt="" />
          <span>光屿电影</span>
        </div>

        <div class="auth-tabs">
          <button type="button" class="auth-tab" :class="{ active: loginType === 'user' }" @click="loginType = 'user'">
            <el-icon><User /></el-icon>用户登录
          </button>
          <button type="button" class="auth-tab" :class="{ active: loginType === 'admin' }" @click="loginType = 'admin'">
            <el-icon><Lock /></el-icon>管理员登录
          </button>
        </div>

        <h1 class="auth-title">欢迎回到光屿</h1>
        <p class="auth-sub">登录后即可选座购票、管理想看片单与影评</p>

        <div class="auth-form">
          <el-input
            v-model="form.username"
            size="large"
            placeholder="用户名 / 管理员账号"
            :prefix-icon="User"
            maxlength="30"
            @keyup.enter="handleLogin"
          />
          <el-input
            v-model="form.password"
            size="large"
            type="password"
            placeholder="密码"
            :prefix-icon="Lock"
            show-password
            maxlength="30"
            @keyup.enter="handleLogin"
          />
          <el-button type="primary" class="auth-btn" size="large" :loading="loading" @click="handleLogin">进入光屿</el-button>
        </div>

        <div class="auth-foot">
          <router-link to="/forgot-password" class="auth-forgot">忘记密码？</router-link>
          <br />
          第一次来光屿？<router-link :to="{ path: '/register', query: route.query.redirect ? { redirect: route.query.redirect } : {} }" class="auth-link">立即注册</router-link>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { login } from '../../api/portal'
import { useUserStore } from '../../stores/useUserStore'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const loginType = ref('user')
const loading = ref(false)
const form = reactive({ username: '', password: '' })

function handleLogin() {
  if (loading.value) return
  if (!form.username.trim()) {
    ElMessage.warning('请输入用户名')
    return
  }
  if (!form.password) {
    ElMessage.warning('请输入密码')
    return
  }
  loading.value = true
  login({ username: form.username.trim(), password: form.password, loginType: loginType.value })
    .then((res) => {
      store.setLogin(res.data.token, res.data.user)
      ElMessage.success('登录成功')
      let redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
      if (loginType.value === 'admin') {
        router.replace(redirect.startsWith('/admin') ? redirect : '/admin/dashboard')
      } else {
        if (!redirect || redirect.startsWith('/login') || redirect.startsWith('/register') || redirect.startsWith('/admin')) {
          redirect = '/'
        }
        router.replace(redirect)
      }
    })
    .catch(() => {})
    .finally(() => {
      loading.value = false
    })
}

onMounted(() => {
  if (route.query.tab === 'admin') loginType.value = 'admin'
})
</script>

<style scoped>
.auth-page {
  position: relative;
  min-height: 100vh;
  padding: 36px 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(560px 360px at 82% 12%, rgba(255, 228, 176, 0.55), transparent 68%),
    radial-gradient(640px 460px at 12% 86%, rgba(153, 213, 247, 0.5), transparent 72%),
    linear-gradient(155deg, #ecf9ff 0%, #f8fcff 48%, #fffaf3 100%);
  overflow: hidden;
}

.auth-orb {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
  filter: blur(4px);
}

.orb-one {
  width: 180px;
  height: 180px;
  left: 6%;
  top: 12%;
  background: radial-gradient(circle at 35% 30%, rgba(255, 255, 255, 0.9), rgba(190, 228, 248, 0.35) 60%, transparent 72%);
}

.orb-two {
  width: 120px;
  height: 120px;
  right: 8%;
  bottom: 10%;
  background: radial-gradient(circle at 40% 35%, rgba(255, 245, 224, 0.9), rgba(255, 218, 163, 0.3) 60%, transparent 72%);
}

.auth-card {
  position: relative;
  z-index: 1;
  width: 930px;
  max-width: 100%;
  min-height: 560px;
  display: grid;
  grid-template-columns: 1.04fr 1fr;
  border-radius: 34px;
  overflow: hidden;
  background: #ffffff;
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 32px 90px rgba(83, 146, 186, 0.22), 0 2px 0 #fff inset;
}

.auth-visual {
  position: relative;
  padding: 40px 40px 34px;
  display: flex;
  flex-direction: column;
  background:
    radial-gradient(320px 220px at 82% 16%, rgba(255, 236, 196, 0.9), transparent 70%),
    radial-gradient(380px 260px at 8% 92%, rgba(160, 219, 248, 0.7), transparent 72%),
    linear-gradient(150deg, #dff4ff 0%, #eefaff 46%, #fff7ea 100%);
  overflow: hidden;
}

.auth-visual::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, transparent 52%, rgba(255, 255, 255, 0.42) 100%);
  pointer-events: none;
}

.visual-brand {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 12px;
}

.visual-logo {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  box-shadow: 0 10px 22px rgba(102, 179, 221, 0.32);
}

.visual-brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.visual-brand-text strong {
  font-family: var(--font-serif);
  font-size: 21px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 2px;
}

.visual-brand-text span {
  font-size: 9px;
  letter-spacing: 2.8px;
  color: var(--sky-600);
  opacity: 0.78;
}

.visual-copy {
  position: relative;
  z-index: 2;
  margin-top: 54px;
}

.visual-kicker {
  margin: 0 0 12px;
  font-size: 10.5px;
  font-weight: 600;
  letter-spacing: 3.2px;
  color: var(--brand-dark);
}

.visual-copy h2 {
  margin: 0;
  font-family: var(--font-serif);
  font-size: 38px;
  line-height: 1.34;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 4px;
}

.visual-desc {
  margin: 18px 0 0;
  font-size: 13.5px;
  line-height: 1.9;
  color: var(--text-2);
  letter-spacing: 0.5px;
}

.visual-wave {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 44px;
  height: 180px;
  z-index: 1;
  pointer-events: none;
}

.wave-sun {
  position: absolute;
  right: 48px;
  top: 4px;
  width: 78px;
  height: 78px;
  border-radius: 50%;
  background: radial-gradient(circle at 40% 35%, #fffdf5, #ffe8b8 58%, #ffd690 100%);
  box-shadow: 0 0 0 14px rgba(255, 227, 173, 0.28), 0 0 46px rgba(255, 214, 150, 0.55);
}

.wave-island {
  position: absolute;
  left: 34px;
  right: 70px;
  bottom: 44px;
  height: 86px;
  background: linear-gradient(160deg, #ffffff 0%, #eaf8ff 48%, #d8f0fc 100%);
  border-radius: 50% 50% 42% 58% / 70% 64% 36% 30%;
  box-shadow: 0 18px 36px rgba(102, 160, 197, 0.16);
}

.wave-line {
  position: absolute;
  left: 20px;
  right: 20px;
  height: 26px;
  border-radius: 50%;
  border-top: 2px solid rgba(255, 255, 255, 0.9);
}

.line-a { bottom: 26px; }
.line-b { bottom: 4px; opacity: 0.55; transform: scaleX(0.86); }

.visual-points {
  position: relative;
  z-index: 2;
  margin-top: auto;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.visual-points li {
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 12px;
  color: var(--text-2);
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 4px 12px rgba(96, 153, 190, 0.1);
}

.auth-panel {
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 42px 46px 36px;
  background: #ffffff;
}

.auth-mobile-brand {
  display: none;
}

.auth-tabs {
  display: flex;
  padding: 5px;
  border-radius: 999px;
  background: #f0f9ff;
  border: 1px solid #e5f3fc;
  margin-bottom: 26px;
}

.auth-tab {
  flex: 1;
  height: 40px;
  border: none;
  border-radius: 999px;
  background: transparent;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  font-size: 13.5px;
  color: var(--text-2);
  cursor: pointer;
  transition: all 0.2s ease;
}

.auth-tab:hover {
  color: var(--brand-dark);
}

.auth-tab.active {
  background: #fff;
  color: var(--brand-dark);
  font-weight: 600;
  box-shadow: 0 6px 16px rgba(102, 179, 221, 0.18);
}

.auth-tab .el-icon {
  font-size: 15px;
}

.auth-title {
  margin: 0;
  font-family: var(--font-serif);
  font-size: 28px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 1.8px;
}

.auth-sub {
  margin: 8px 0 24px;
  font-size: 13px;
  color: var(--text-3);
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.auth-form :deep(.el-input__wrapper) {
  height: 48px;
  padding: 0 15px;
  border-radius: 14px !important;
  background: #f8fcff;
}

.auth-form :deep(.el-input__inner) {
  font-size: 14px;
}

.auth-btn {
  height: 50px;
  margin-top: 8px;
  border-radius: 999px !important;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 1.5px;
}

.auth-foot {
  margin-top: 22px;
  text-align: center;
  font-size: 13px;
  color: var(--text-3);
}

.auth-link {
  color: var(--brand-dark);
  font-weight: 600;
  margin-left: 4px;
}

.auth-forgot {
  color: var(--text-3);
  font-size: 12.5px;
}
.auth-forgot:hover { color: var(--brand-dark); text-decoration: underline; }
.auth-link:hover {
  text-decoration: underline;
  text-underline-offset: 3px;
}

@media (max-width: 860px) {
  .auth-card {
    grid-template-columns: 1fr;
    max-width: 460px;
    min-height: 0;
    border-radius: 28px;
  }
  .auth-visual { display: none; }
  .auth-panel { padding: 30px 26px 28px; }
  .auth-mobile-brand {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 9px;
    margin-bottom: 20px;
  }
  .auth-mobile-brand img {
    width: 36px;
    height: 36px;
    border-radius: 11px;
    box-shadow: 0 6px 14px rgba(102, 179, 221, 0.3);
  }
  .auth-mobile-brand span {
    font-family: var(--font-serif);
    font-size: 20px;
    font-weight: 700;
    color: var(--ink);
    letter-spacing: 2px;
  }
}

@media (max-width: 720px) {
  .auth-page { padding: 18px 14px; }
  .auth-panel { padding: 24px 18px 22px; }
  .auth-title { font-size: 23px; }
  .auth-tabs { margin-bottom: 20px; }
  .auth-tab { font-size: 12.5px; height: 38px; }
  .auth-form :deep(.el-input__wrapper) { height: 44px; }
  .auth-btn { height: 46px; }
}
</style>
