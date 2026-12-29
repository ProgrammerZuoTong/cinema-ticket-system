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
          <p class="visual-kicker">ACCOUNT RECOVERY</p>
          <h2>找回密码<br />重回光屿</h2>
          <p class="visual-desc">通过注册邮箱验证身份，<br />即可重新设置你的登录密码。</p>
        </div>
        <div class="visual-wave" aria-hidden="true">
          <span class="wave-sun"></span>
          <span class="wave-island"></span>
          <span class="wave-line line-a"></span>
          <span class="wave-line line-b"></span>
        </div>
        <ul class="visual-points">
          <li>图形验证码</li>
          <li>邮箱验证</li>
          <li>安全重置</li>
        </ul>
      </aside>

      <section class="auth-panel">
        <div class="auth-mobile-brand">
          <img src="/gy-logo.svg" alt="" />
          <span>光屿电影</span>
        </div>

        <h1 class="auth-title">找回密码</h1>
        <p class="auth-sub">{{ step === 1 ? '验证身份后，我们将发送重置码到你的邮箱' : '请输入邮箱收到的重置码并设置新密码' }}</p>

        <div class="auth-steps">
          <span :class="{ active: step >= 1 }">1. 验证身份</span>
          <i></i>
          <span :class="{ active: step >= 2 }">2. 重置密码</span>
        </div>

        <!-- 步骤1：身份验证 -->
        <div v-if="step === 1" class="auth-form">
          <el-input v-model="form.username" size="large" placeholder="用户名" :prefix-icon="User" maxlength="30" />
          <el-input v-model="form.email" size="large" placeholder="注册邮箱" :prefix-icon="Message" maxlength="60" />
          <div v-if="captcha.enabled" class="captcha-row">
            <el-input v-model="form.captchaCode" size="large" placeholder="图形验证码" :prefix-icon="Key" maxlength="10" @keyup.enter="handleSend" />
            <button type="button" class="captcha-img" title="点击刷新" @click="loadCaptcha">
              <img v-if="captcha.image" :src="captcha.image" alt="验证码" />
              <span v-else>加载中</span>
            </button>
          </div>
          <p v-if="devCode" class="dev-tip">开发模式重置码：<b>{{ devCode }}</b></p>
          <el-button type="primary" class="auth-btn" size="large" :loading="loading" @click="handleSend">获取重置码</el-button>
        </div>

        <!-- 步骤2：重置密码 -->
        <div v-else class="auth-form">
          <el-input v-model="reset.code" size="large" placeholder="6 位重置码" :prefix-icon="Key" maxlength="6" />
          <el-input v-model="reset.newPassword" size="large" type="password" placeholder="新密码（6-20 位）" :prefix-icon="Lock" show-password maxlength="20" />
          <el-input v-model="reset.confirmPassword" size="large" type="password" placeholder="确认新密码" :prefix-icon="Lock" show-password maxlength="20" @keyup.enter="handleReset" />
          <el-button type="primary" class="auth-btn" size="large" :loading="loading" @click="handleReset">确认重置</el-button>
          <el-button class="auth-btn-ghost" size="large" @click="backToStep1">上一步</el-button>
        </div>

        <div class="auth-foot">
          想起来了？<router-link to="/login" class="auth-link">返回登录</router-link>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { User, Lock, Message, Key } from '@element-plus/icons-vue'
import { getCaptcha, sendResetCode, resetPassword } from '../../api/portal'
import { useUserStore } from '../../stores/useUserStore'

const store = useUserStore()
const step = ref(1)
const loading = ref(false)
const captcha = reactive({ key: '', image: '', devCode: '', enabled: true })
const devCode = ref('')
const form = reactive({ username: '', email: '', captchaCode: '' })
const reset = reactive({ code: '', newPassword: '', confirmPassword: '' })

function loadCaptcha() {
  getCaptcha()
    .then((res) => {
      captcha.key = res.data.key
      captcha.image = res.data.image
      captcha.devCode = res.data.devCode || ''
      captcha.enabled = res.data.enabled !== false
      form.captchaCode = ''
    })
    .catch(() => {})
}

function handleSend() {
  if (!form.username.trim()) return ElMessage.warning('请输入用户名')
  if (!form.email.trim()) return ElMessage.warning('请输入注册邮箱')
  if (captcha.enabled && !form.captchaCode.trim()) return ElMessage.warning('请输入图形验证码')
  loading.value = true
  sendResetCode({
    username: form.username.trim(),
    email: form.email.trim(),
    captchaKey: captcha.key,
    captchaCode: form.captchaCode.trim()
  })
    .then((res) => {
      ElMessage.success('重置码已发送')
      devCode.value = res.data.devCode || ''
      step.value = 2
    })
    .catch(() => loadCaptcha())
    .finally(() => { loading.value = false })
}

function backToStep1() {
  step.value = 1
  reset.code = ''
  reset.newPassword = ''
  reset.confirmPassword = ''
  loadCaptcha()
}

function handleReset() {
  if (!reset.code.trim()) return ElMessage.warning('请输入重置码')
  if (!reset.newPassword) return ElMessage.warning('请输入新密码')
  if (reset.newPassword.length < 6 || reset.newPassword.length > 20) return ElMessage.warning('新密码需为 6-20 位')
  if (reset.newPassword !== reset.confirmPassword) return ElMessage.warning('两次输入的新密码不一致')
  loading.value = true
  resetPassword({
    username: form.username.trim(),
    email: form.email.trim(),
    code: reset.code.trim(),
    newPassword: reset.newPassword
  })
    .then(() => {
      ElMessage.success('密码重置成功，请重新登录')
      store.logout()
      setTimeout(() => { window.location.href = '/login' }, 800)
    })
    .catch(() => {})
    .finally(() => { loading.value = false })
}

onMounted(loadCaptcha)
</script>

<style scoped>
.auth-page {
  position: relative;
  min-height: 100vh;
  padding: 36px 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background:
    radial-gradient(560px 360px at 82% 12%, rgba(255, 228, 176, 0.55), transparent 68%),
    radial-gradient(640px 460px at 12% 86%, rgba(153, 213, 247, 0.5), transparent 72%),
    linear-gradient(155deg, #ecf9ff 0%, #f8fcff 48%, #fffaf3 100%);
}
.auth-orb { position: absolute; border-radius: 50%; pointer-events: none; filter: blur(4px); }
.orb-one { width: 180px; height: 180px; left: 6%; top: 12%; background: radial-gradient(circle at 35% 30%, rgba(255,255,255,.9), rgba(190,228,248,.35) 60%, transparent 72%); }
.orb-two { width: 120px; height: 120px; right: 8%; bottom: 10%; background: radial-gradient(circle at 40% 35%, rgba(255,245,224,.9), rgba(255,218,163,.3) 60%, transparent 72%); }
.auth-card {
  position: relative; z-index: 1; width: 930px; max-width: 100%; min-height: 560px;
  display: grid; grid-template-columns: 1.04fr 1fr; border-radius: 34px; overflow: hidden;
  background: #fff; border: 1px solid rgba(255,255,255,.95);
  box-shadow: 0 32px 90px rgba(83,146,186,.22), 0 2px 0 #fff inset;
}
.auth-visual {
  position: relative; padding: 40px 40px 34px; display: flex; flex-direction: column; overflow: hidden;
  background: radial-gradient(320px 220px at 82% 16%, rgba(255,236,196,.9), transparent 70%),
    radial-gradient(380px 260px at 8% 92%, rgba(160,219,248,.7), transparent 72%),
    linear-gradient(150deg, #dff4ff 0%, #eefaff 46%, #fff7ea 100%);
}
.auth-visual::after { content: ''; position: absolute; inset: 0; background: linear-gradient(180deg, transparent 52%, rgba(255,255,255,.42) 100%); pointer-events: none; }
.visual-brand { position: relative; z-index: 2; display: flex; align-items: center; gap: 12px; }
.visual-logo { width: 44px; height: 44px; border-radius: 14px; box-shadow: 0 10px 22px rgba(102,179,221,.32); }
.visual-brand-text { display: flex; flex-direction: column; line-height: 1.25; }
.visual-brand-text strong { font-family: var(--font-serif); font-size: 21px; font-weight: 700; color: var(--ink); letter-spacing: 2px; }
.visual-brand-text span { font-size: 9px; letter-spacing: 2.8px; color: var(--sky-600); opacity: .78; }
.visual-copy { position: relative; z-index: 2; margin-top: 54px; }
.visual-kicker { margin: 0 0 12px; font-size: 10.5px; font-weight: 600; letter-spacing: 3.2px; color: var(--brand-dark); }
.visual-copy h2 { margin: 0; font-family: var(--font-serif); font-size: 38px; line-height: 1.34; font-weight: 700; color: var(--ink); letter-spacing: 4px; }
.visual-desc { margin: 18px 0 0; font-size: 13.5px; line-height: 1.9; color: var(--text-2); letter-spacing: .5px; }
.visual-wave { position: absolute; left: 0; right: 0; bottom: 44px; height: 180px; z-index: 1; pointer-events: none; }
.wave-sun { position: absolute; right: 48px; top: 4px; width: 78px; height: 78px; border-radius: 50%; background: radial-gradient(circle at 40% 35%, #fffdf5, #ffe8b8 58%, #ffd690 100%); box-shadow: 0 0 0 14px rgba(255,227,173,.28), 0 0 46px rgba(255,214,150,.55); }
.wave-island { position: absolute; left: 34px; right: 70px; bottom: 44px; height: 86px; background: linear-gradient(160deg, #fff 0%, #eaf8ff 48%, #d8f0fc 100%); border-radius: 50% 50% 42% 58% / 70% 64% 36% 30%; box-shadow: 0 18px 36px rgba(102,160,197,.16); }
.wave-line { position: absolute; left: 20px; right: 20px; height: 26px; border-radius: 50%; border-top: 2px solid rgba(255,255,255,.9); }
.line-a { bottom: 26px; }
.line-b { bottom: 4px; opacity: .55; transform: scaleX(.86); }
.visual-points { position: relative; z-index: 2; margin-top: auto; display: flex; flex-wrap: wrap; gap: 8px; }
.visual-points li { padding: 6px 14px; border-radius: 999px; font-size: 12px; color: var(--text-2); background: rgba(255,255,255,.72); border: 1px solid rgba(255,255,255,.95); box-shadow: 0 4px 12px rgba(96,153,190,.1); }
.auth-panel { display: flex; flex-direction: column; justify-content: center; padding: 42px 46px 36px; background: #fff; }
.auth-mobile-brand { display: none; }
.auth-title { margin: 0; font-family: var(--font-serif); font-size: 28px; font-weight: 700; color: var(--ink); letter-spacing: 1.8px; }
.auth-sub { margin: 8px 0 18px; font-size: 13px; color: var(--text-3); }
.auth-steps { display: flex; align-items: center; gap: 10px; margin-bottom: 22px; font-size: 12px; color: var(--text-4); }
.auth-steps span { padding: 5px 12px; border-radius: 999px; background: #f2f8fc; }
.auth-steps span.active { background: #e2f3fd; color: var(--brand-dark); font-weight: 600; }
.auth-steps i { flex: 0 0 24px; height: 1px; background: #d9e8f2; }
.auth-form { display: flex; flex-direction: column; gap: 14px; }
.auth-form :deep(.el-input__wrapper) { height: 48px; padding: 0 15px; border-radius: 14px !important; background: #f8fcff; }
.auth-form :deep(.el-input__inner) { font-size: 14px; }
.captcha-row { display: flex; gap: 10px; }
.captcha-row .el-input { flex: 1; }
.captcha-img { flex: 0 0 130px; height: 48px; border: 1px solid #d9e8f2; border-radius: 14px; background: #f8fcff; overflow: hidden; cursor: pointer; padding: 0; display: flex; align-items: center; justify-content: center; font-size: 12px; color: var(--text-4); }
.captcha-img img { width: 100%; height: 100%; object-fit: cover; }
.dev-tip { margin: 0; font-size: 12px; color: var(--brand-dark); background: #eef8ff; border-radius: 8px; padding: 6px 10px; }
.dev-tip b { letter-spacing: 1px; }
.auth-btn { height: 50px; margin-top: 8px; border-radius: 999px !important; font-size: 15px; font-weight: 600; letter-spacing: 1.5px; }
.auth-btn-ghost { height: 44px; border-radius: 999px !important; }
.auth-foot { margin-top: 22px; text-align: center; font-size: 13px; color: var(--text-3); }
.auth-link { color: var(--brand-dark); font-weight: 600; margin-left: 4px; }
.auth-link:hover { text-decoration: underline; text-underline-offset: 3px; }
@media (max-width: 860px) {
  .auth-card { grid-template-columns: 1fr; max-width: 460px; min-height: 0; border-radius: 28px; }
  .auth-visual { display: none; }
  .auth-panel { padding: 30px 26px 28px; }
  .auth-mobile-brand { display: flex; align-items: center; justify-content: center; gap: 9px; margin-bottom: 20px; }
  .auth-mobile-brand img { width: 36px; height: 36px; border-radius: 11px; box-shadow: 0 6px 14px rgba(102,179,221,.3); }
  .auth-mobile-brand span { font-family: var(--font-serif); font-size: 20px; font-weight: 700; color: var(--ink); letter-spacing: 2px; }
}
@media (max-width: 720px) {
  .auth-page { padding: 18px 14px; }
  .auth-panel { padding: 24px 18px 22px; }
  .auth-title { font-size: 23px; }
  .auth-form :deep(.el-input__wrapper) { height: 44px; }
  .captcha-img { height: 44px; flex-basis: 120px; }
  .auth-btn { height: 46px; }
}
</style>
