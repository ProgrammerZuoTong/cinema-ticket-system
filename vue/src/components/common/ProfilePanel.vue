<template>
  <div class="profile-panel">
    <!-- 顶部深色个人信息横幅 -->
    <div class="profile-banner">
      <div class="avatar-box">
        <img class="avatar-img" :src="fileUrl(form.avatar || DEFAULT_AVATAR)" @error="onAvatarError" alt="头像" />
        <div class="avatar-camera" :class="{ loading: uploading }" title="更换头像" @click="chooseAvatar">
          <el-icon><Camera /></el-icon>
        </div>
        <input ref="fileInput" type="file" accept="image/jpeg,image/png,image/webp,image/gif" class="hidden-file" @change="onAvatarChange" />
      </div>
      <div class="banner-info">
        <div class="banner-username">{{ profile.username }}</div>
        <div class="banner-nickname">{{ profile.nickname || '未设置昵称' }}</div>
      </div>
    </div>

    <div class="profile-grid">
      <!-- 基本信息 -->
      <div class="p-card">
        <div class="p-card-head">
          <el-icon class="head-icon"><User /></el-icon>
          <span>基本信息</span>
        </div>
        <div class="p-divider"></div>
        <div class="p-form">
          <div class="p-row">
            <label>用户名</label>
            <div class="p-static">{{ profile.username }}</div>
          </div>
          <div class="p-row">
            <label>昵称</label>
            <el-input v-model="form.nickname" maxlength="20" placeholder="请输入昵称" />
          </div>
          <div class="p-row">
            <label>手机号</label>
            <el-input v-model="form.phone" maxlength="11" placeholder="请输入手机号" />
          </div>
          <div class="p-row">
            <label>邮箱</label>
            <el-input v-model="form.email" placeholder="请输入邮箱" />
          </div>
          <el-button type="primary" class="p-btn-red" :loading="savingProfile" @click="saveProfile">保存修改</el-button>
        </div>
      </div>

      <!-- 修改密码 -->
      <div class="p-card">
        <div class="p-card-head">
          <el-icon class="head-icon"><Lock /></el-icon>
          <span>修改密码</span>
        </div>
        <div class="p-divider"></div>
        <div class="p-form">
          <div class="p-row">
            <label>原密码</label>
            <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="请输入原密码" />
          </div>
          <div class="p-row">
            <label>新密码</label>
            <el-input v-model="pwd.newPassword" type="password" show-password placeholder="输入新密码" />
          </div>
          <el-button class="p-btn-navy" :loading="savingPwd" @click="savePassword">确认修改</el-button>
          <div class="p-pwd-hint">忘记原密码？<router-link to="/forgot-password">通过邮箱找回</router-link></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Camera, Lock, User } from '@element-plus/icons-vue'
import { getProfile, updateProfile, updatePassword, uploadFile } from '../../api/portal'
import { useUserStore } from '../../stores/useUserStore'
import { fileUrl, DEFAULT_AVATAR } from '../../utils/fileUrl'

const store = useUserStore()
const profile = reactive({ id: null, username: '', nickname: '', phone: '', email: '', avatar: '' })
const form = reactive({ nickname: '', phone: '', email: '', avatar: '' })
const pwd = reactive({ oldPassword: '', newPassword: '' })
const savingProfile = ref(false)
const savingPwd = ref(false)
const uploading = ref(false)
const fileInput = ref(null)

function fillProfile(data) {
  Object.assign(profile, data || {})
  form.nickname = data?.nickname || ''
  form.phone = data?.phone || ''
  form.email = data?.email || ''
  form.avatar = data?.avatar || ''
}

async function load() {
  try {
    const res = await getProfile()
    fillProfile(res.data)
  } catch (e) {
    // 拦截器已提示
  }
}

async function saveProfile() {
  if (!form.nickname.trim()) {
    ElMessage.warning('昵称不能为空')
    return
  }
  savingProfile.value = true
  try {
    const res = await updateProfile({
      nickname: form.nickname.trim(),
      phone: form.phone.trim(),
      email: form.email.trim(),
      avatar: form.avatar
    })
    fillProfile(res.data)
    store.setUser(res.data)
    ElMessage.success('保存成功')
  } catch (e) {
    // ignore
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  if (!pwd.oldPassword) {
    ElMessage.warning('请输入原密码')
    return
  }
  if (!pwd.newPassword) {
    ElMessage.warning('请输入新密码')
    return
  }
  if (pwd.newPassword.length < 6 || pwd.newPassword.length > 20) {
    ElMessage.warning('新密码长度需为 6-20 位')
    return
  }
  savingPwd.value = true
  try {
    await updatePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码修改成功')
    pwd.oldPassword = ''
    pwd.newPassword = ''
  } catch (e) {
    // ignore
  } finally {
    savingPwd.value = false
  }
}

function chooseAvatar() {
  if (uploading.value) return
  fileInput.value && fileInput.value.click()
}

async function onAvatarChange(e) {
  const file = e.target.files && e.target.files[0]
  e.target.value = ''
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5MB')
    return
  }
  uploading.value = true
  try {
    const up = await uploadFile(file)
    const url = up.data.url
    const res = await updateProfile({ nickname: form.nickname, phone: form.phone, email: form.email, avatar: url })
    fillProfile(res.data)
    store.setUser(res.data)
    ElMessage.success('头像已更新')
  } catch (err) {
    // ignore
  } finally {
    uploading.value = false
  }
}

function onAvatarError(e) {
  e.target.src = DEFAULT_AVATAR
}

onMounted(load)
</script>

<style scoped>
.profile-banner {
  position: relative;
  height: 152px;
  padding: 0 36px;
  border-radius: 26px;
  overflow: hidden;
  display: flex;
  align-items: center;
  gap: 20px;
  background:
    radial-gradient(300px 200px at 88% 12%, rgba(255, 232, 188, 0.95), transparent 70%),
    radial-gradient(360px 240px at 6% 100%, rgba(157, 216, 247, 0.72), transparent 72%),
    linear-gradient(135deg, #e2f5ff 0%, #f1fbff 48%, #fff7ea 100%);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 18px 46px rgba(92, 150, 187, 0.16);
}

.profile-banner::before {
  content: '';
  position: absolute;
  right: 70px;
  top: -46px;
  width: 130px;
  height: 130px;
  border-radius: 50%;
  background: radial-gradient(circle at 40% 35%, #fffdf6, #ffe8b8 58%, #ffd690 100%);
  box-shadow: 0 0 0 18px rgba(255, 231, 185, 0.25), 0 0 46px rgba(255, 216, 152, 0.5);
}

.profile-banner::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -70px;
  height: 150px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.55);
  box-shadow: 0 -2px 0 rgba(255, 255, 255, 0.75);
  pointer-events: none;
}

.avatar-box {
  position: relative;
  z-index: 2;
  width: 80px;
  height: 80px;
  flex-shrink: 0;
}

.avatar-img {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid #ffffff;
  background: #e7f5fd;
  box-shadow: 0 8px 22px rgba(86, 145, 183, 0.22);
}

.avatar-camera {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: linear-gradient(135deg, #86cdf0, #5faedb);
  border: 2px solid #fff;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(102, 179, 221, 0.4);
  transition: transform 0.2s;
}

.avatar-camera:hover {
  transform: scale(1.08);
}

.avatar-camera.loading {
  opacity: 0.7;
}

.hidden-file {
  display: none;
}

.banner-info {
  position: relative;
  z-index: 2;
}

.banner-username {
  font-family: var(--font-serif);
  font-size: 25px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.3;
  letter-spacing: 1.5px;
}

.banner-nickname {
  margin-top: 4px;
  font-size: 13px;
  color: var(--text-2);
}

.profile-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 18px;
  margin-top: 20px;
  align-items: start;
}

.p-card {
  padding: 22px 26px 26px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.84);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 12px 32px rgba(96, 153, 190, 0.11);
  backdrop-filter: blur(10px);
}

.p-card-head {
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-serif);
  font-size: 17px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 1px;
}

.head-icon {
  color: var(--brand);
  font-size: 18px;
}

.p-divider {
  height: 1px;
  background: linear-gradient(90deg, #d9eefb, transparent);
  margin: 13px 0 19px;
}

.p-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.p-row label {
  width: 62px;
  flex-shrink: 0;
  font-size: 13px;
  color: var(--text-3);
}

.p-static {
  flex: 1;
  height: 36px;
  padding: 0 13px;
  display: flex;
  align-items: center;
  font-size: 14px;
  color: var(--text-2);
  border-radius: 12px;
  background: #f5fbff;
  border: 1px solid #e4f3fc;
}

.p-btn-red {
  width: 100%;
  height: 44px;
  margin-top: 8px;
  border-radius: 999px;
  font-size: 14px;
  font-weight: 600;
}

.p-btn-navy {
  width: 100%;
  height: 44px;
  margin-top: 8px;
  border: none;
  border-radius: 999px;
  font-size: 14px;
  font-weight: 600;
  background: linear-gradient(135deg, #dff3ff 0%, #c9eafb 100%);
  color: var(--brand-dark);
  box-shadow: inset 0 0 0 1px #b3e0f6;
  transition: all 0.2s ease;
}

.p-btn-navy:hover,
.p-btn-navy:focus {
  background: linear-gradient(135deg, #d2eeff 0%, #bce4f9 100%);
  color: var(--brand-dark);
  box-shadow: 0 8px 18px rgba(102, 179, 221, 0.16), inset 0 0 0 1px #a6d9f2;
}

@media (max-width: 720px) {
  .profile-banner { height: 136px; padding: 0 20px; gap: 14px; border-radius: 22px; }
  .profile-banner::before { width: 92px; height: 92px; right: 26px; top: -34px; }
  .avatar-box, .avatar-img { width: 64px; height: 64px; }
  .banner-username { font-size: 20px; }
  .banner-nickname { font-size: 12px; }
  .profile-grid { grid-template-columns: 1fr; gap: 14px; margin-top: 14px; }
  .p-card { padding: 18px 16px 20px; border-radius: 18px; }
  .p-row { gap: 9px; margin-bottom: 12px; }
  .p-row label { width: 52px; font-size: 12.5px; }
  .p-static { height: 34px; font-size: 13px; }
}
.p-pwd-hint { margin-top: 4px; font-size: 12px; color: var(--text-3); }
.p-pwd-hint a { color: var(--brand-dark); font-weight: 600; }
.p-pwd-hint a:hover { text-decoration: underline; }
</style>
