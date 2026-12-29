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
          <p class="visual-kicker">WELCOME TO LIGHT ISLAND</p>
          <h2>把喜欢的电影<br />放进片单里</h2>
          <p class="visual-desc">注册一个光屿账号，收藏想看、在线选座，<br />看完再写下一段属于你的影评。</p>
        </div>
        <div class="visual-wave" aria-hidden="true">
          <span class="wave-sun"></span>
          <span class="wave-island"></span>
          <span class="wave-line line-a"></span>
          <span class="wave-line line-b"></span>
        </div>
        <ul class="visual-points">
          <li>注册即登录</li>
          <li>想看片单</li>
          <li>光影记录</li>
        </ul>
      </aside>

      <section class="auth-panel">
        <div class="auth-mobile-brand">
          <img src="/gy-logo.svg" alt="" />
          <span>光屿电影</span>
        </div>

        <h1 class="auth-title">加入光屿</h1>
        <p class="auth-sub">创建账号，把想看的电影放进你的片单</p>

        <div class="auth-form">
          <el-input v-model="form.username" size="large" placeholder="用户名（3-20位字母、数字或下划线）" :prefix-icon="User" maxlength="20" />
          <el-input v-model="form.nickname" size="large" placeholder="昵称（选填）" :prefix-icon="Avatar" maxlength="20" />
          <div class="form-row">
            <el-input v-model="form.phone" size="large" placeholder="手机号（选填）" :prefix-icon="Phone" maxlength="11" />
            <el-input v-model="form.email" size="large" placeholder="邮箱（选填）" :prefix-icon="Message" maxlength="60" />
          </div>
          <div class="form-row">
            <el-input v-model="form.password" size="large" type="password" placeholder="密码（6-20位）" :prefix-icon="Lock" show-password maxlength="20" />
            <el-input v-model="form.confirmPassword" size="large" type="password" placeholder="确认密码" :prefix-icon="Lock" show-password maxlength="20" @keyup.enter="handleRegister" />
          </div>
          <el-button type="primary" class="auth-btn" size="large" :loading="loading" @click="handleRegister">加入光屿并登录</el-button>
        </div>

        <div class="auth-foot">
          已经是光屿会员？<router-link :to="{ path: '/login', query: route.query.redirect ? { redirect: route.query.redirect } : {} }" class="auth-link">立即登录</router-link>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Phone, Message, Avatar } from '@element-plus/icons-vue'
import { register } from '../../api/portal'
import { useUserStore } from '../../stores/useUserStore'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const loading = ref(false)
const form = reactive({
  username: '',
  nickname: '',
  phone: '',
  email: '',
  password: '',
  confirmPassword: ''
})

function handleRegister() {
  if (loading.value) return
  const username = form.username.trim()
  if (!/^[a-zA-Z0-9_]{3,20}$/.test(username)) {
    ElMessage.warning('用户名需为 3-20 位字母、数字或下划线')
    return
  }
  if (form.phone && !/^1[3-9]\d{9}$/.test(form.phone.trim())) {
    ElMessage.warning('手机号格式不正确')
    return
  }
  if (form.email && !/^[\w.-]+@[\w-]+(\.[\w-]+)+$/.test(form.email.trim())) {
    ElMessage.warning('邮箱格式不正确')
    return
  }
  if (form.password.length < 6 || form.password.length > 20) {
    ElMessage.warning('密码长度需为 6-20 位')
    return
  }
  if (form.password !== form.confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  loading.value = true
  register({
    username,
    password: form.password,
    nickname: form.nickname.trim(),
    phone: form.phone.trim(),
    email: form.email.trim()
  })
    .then((res) => {
      store.setLogin(res.data.token, res.data.user)
      ElMessage.success('注册成功，已自动登录')
      const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/') && !route.query.redirect.startsWith('/admin') ? route.query.redirect : '/'
      router.replace(redirect)
    })
    .catch(() => {})
    .finally(() => {
      loading.value = false
    })
}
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
}

.orb-one {
  width: 180px;
  height: 180px;
  left: 5%;
  top: 10%;
  background: radial-gradient(circle at 35% 30%, rgba(255, 255, 255, 0.9), rgba(190, 228, 248, 0.35) 60%, transparent 72%);
}

.orb-two {
  width: 130px;
  height: 130px;
  right: 8%;
  bottom: 9%;
  background: radial-gradient(circle at 40% 35%, rgba(255, 245, 224, 0.9), rgba(255, 218, 163, 0.3) 60%, transparent 72%);
}

.auth-card {
  position: relative;
  z-index: 1;
  width: 980px;
  max-width: 100%;
  min-height: 600px;
  display: grid;
  grid-template-columns: 0.92fr 1.08fr;
  border-radius: 34px;
  overflow: hidden;
  background: #ffffff;
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 32px 90px rgba(83, 146, 186, 0.22);
}

.auth-visual {
  position: relative;
  padding: 40px 38px 34px;
  display: flex;
  flex-direction: column;
  background:
    radial-gradient(320px 220px at 82% 16%, rgba(255, 236, 196, 0.9), transparent 70%),
    radial-gradient(380px 260px at 8% 92%, rgba(160, 219, 248, 0.7), transparent 72%),
    linear-gradient(150deg, #dff4ff 0%, #eefaff 46%, #fff7ea 100%);
  overflow: hidden;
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
  margin-top: 56px;
}

.visual-kicker {
  margin: 0 0 12px;
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 2.8px;
  color: var(--brand-dark);
}

.visual-copy h2 {
  margin: 0;
  font-family: var(--font-serif);
  font-size: 34px;
  line-height: 1.38;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 3px;
}

.visual-desc {
  margin: 18px 0 0;
  font-size: 13px;
  line-height: 1.9;
  color: var(--text-2);
  letter-spacing: 0.4px;
}

.visual-wave {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 48px;
  height: 180px;
  z-index: 1;
  pointer-events: none;
}

.wave-sun {
  position: absolute;
  right: 42px;
  top: 2px;
  width: 74px;
  height: 74px;
  border-radius: 50%;
  background: radial-gradient(circle at 40% 35%, #fffdf5, #ffe8b8 58%, #ffd690 100%);
  box-shadow: 0 0 0 14px rgba(255, 227, 173, 0.28), 0 0 46px rgba(255, 214, 150, 0.55);
}

.wave-island {
  position: absolute;
  left: 30px;
  right: 64px;
  bottom: 44px;
  height: 84px;
  background: linear-gradient(160deg, #ffffff 0%, #eaf8ff 48%, #d8f0fc 100%);
  border-radius: 50% 50% 42% 58% / 70% 64% 36% 30%;
  box-shadow: 0 18px 36px rgba(102, 160, 197, 0.16);
}

.wave-line {
  position: absolute;
  left: 18px;
  right: 18px;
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
  padding: 6px 13px;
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
  padding: 40px 44px 34px;
  background: #ffffff;
}

.auth-mobile-brand {
  display: none;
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
  margin: 8px 0 22px;
  font-size: 13px;
  color: var(--text-3);
}

.auth-form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.auth-form :deep(.el-input__wrapper) {
  height: 46px;
  padding: 0 14px;
  border-radius: 14px !important;
  background: #f8fcff;
}

.auth-form :deep(.el-input__inner) {
  font-size: 13.5px;
}

.auth-btn {
  height: 50px;
  margin-top: 8px;
  border-radius: 999px !important;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 1.2px;
}

.auth-foot {
  margin-top: 20px;
  text-align: center;
  font-size: 13px;
  color: var(--text-3);
}

.auth-link {
  color: var(--brand-dark);
  font-weight: 600;
  margin-left: 4px;
}

.auth-link:hover {
  text-decoration: underline;
  text-underline-offset: 3px;
}

@media (max-width: 900px) {
  .auth-card {
    grid-template-columns: 1fr;
    max-width: 480px;
    min-height: 0;
    border-radius: 28px;
  }
  .auth-visual { display: none; }
  .auth-panel { padding: 30px 26px 26px; }
  .auth-mobile-brand {
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 9px;
    margin-bottom: 18px;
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
  .form-row { grid-template-columns: 1fr; gap: 12px; }
  .auth-form :deep(.el-input__wrapper) { height: 44px; }
  .auth-btn { height: 46px; }
}
</style>
