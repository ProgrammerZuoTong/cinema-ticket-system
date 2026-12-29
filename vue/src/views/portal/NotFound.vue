<template>
  <div class="not-found">
    <div class="nf-code">404</div>
    <p class="nf-text">抱歉，您访问的页面不存在或已被移除</p>
    <el-button type="primary" @click="router.replace('/')">返回首页</el-button>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<style scoped>
.not-found {
  position: relative;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
  padding: 24px;
  background:
    radial-gradient(520px 320px at 76% 18%, rgba(255, 228, 180, 0.55), transparent 68%),
    radial-gradient(620px 420px at 18% 78%, rgba(156, 216, 247, 0.45), transparent 70%),
    linear-gradient(160deg, #f2fbff 0%, #fafdff 55%, #fffaf3 100%);
  overflow: hidden;
}

.not-found::before {
  content: '';
  position: absolute;
  width: 360px;
  height: 360px;
  border-radius: 50%;
  border: 1.5px dashed rgba(122, 197, 235, 0.38);
  animation: nf-float 9s ease-in-out infinite;
}

@keyframes nf-float {
  50% { transform: translateY(-12px) rotate(8deg); }
}

.nf-code {
  position: relative;
  font-family: var(--font-serif);
  font-size: 118px;
  font-weight: 700;
  line-height: 1;
  letter-spacing: 6px;
  background: linear-gradient(140deg, #a9dff8 0%, #5faedb 46%, #f4c375 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  filter: drop-shadow(0 14px 24px rgba(102, 179, 221, 0.22));
}

.nf-text {
  position: relative;
  margin: 0 0 10px;
  font-size: 14.5px;
  color: var(--text-2);
  letter-spacing: 1.5px;
}

.not-found .el-button {
  position: relative;
  height: 42px;
  padding: 0 30px;
  border-radius: 999px;
}
</style>
