<template>
  <div class="center-page container">
    <section class="center-hero">
      <div class="me-left">
        <img class="me-avatar" :src="fileUrl(overview.avatar || store.avatar)" @error="onAvatarError" alt="头像" />
        <div class="me-info">
          <div class="me-name">
            {{ overview.nickname || overview.username || store.nickname }}
            <span class="level-badge" :class="'lv' + (overview.levelCode || 1)">{{ overview.levelName || '普通影迷' }}</span>
          </div>
          <div class="me-sub">@{{ overview.username || store.user?.username }} · 把喜欢的电影都收进片单</div>
          <div class="level-bar">
            <div class="level-bar-inner" :style="{ width: progress + '%' }"></div>
          </div>
          <div class="level-tip">
            累计消费 ¥{{ formatMoney(overview.totalSpent) }}
            <template v-if="overview.nextLevelName">
              · 再消费 ¥{{ formatMoney(overview.nextNeed) }} 升级 {{ overview.nextLevelName }}
            </template>
            <template v-else> · 已是最高等级</template>
          </div>
        </div>
      </div>
      <el-button round class="edit-btn" @click="router.push('/profile')">编辑资料</el-button>
    </section>

    <section class="stat-grid">
      <button type="button" class="stat-card" @click="router.push('/my/orders')">
        <span class="stat-num">{{ overview.orderCount ?? 0 }}</span>
        <span class="stat-label">全部订单</span>
      </button>
      <button type="button" class="stat-card" @click="router.push('/my/orders?status=0')">
        <span class="stat-num">{{ overview.pendingCount ?? 0 }}</span>
        <span class="stat-label">待支付</span>
      </button>
      <button type="button" class="stat-card" @click="router.push('/my/watchlist')">
        <span class="stat-num">{{ overview.wantCount ?? 0 }}</span>
        <span class="stat-label">想看</span>
      </button>
      <button type="button" class="stat-card" @click="router.push('/my/watchlist?type=2')">
        <span class="stat-num">{{ overview.seenCount ?? 0 }}</span>
        <span class="stat-label">看过</span>
      </button>
      <button type="button" class="stat-card" @click="router.push('/my/comments')">
        <span class="stat-num">{{ overview.commentCount ?? 0 }}</span>
        <span class="stat-label">影评</span>
      </button>
    </section>

    <div class="center-section-head">
      <h2 class="bar-title">我的服务</h2>
    </div>
    <section class="entry-grid">
      <button v-for="e in entries" :key="e.to + e.title" type="button" class="entry-card" @click="router.push(e.to)">
        <span class="entry-icon" :class="e.tone"><el-icon><component :is="e.icon" /></el-icon></span>
        <span class="entry-body">
          <strong>{{ e.title }}</strong>
          <span>{{ e.desc }}</span>
        </span>
        <el-icon class="entry-arrow"><ArrowRight /></el-icon>
      </button>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowRight, ChatDotRound, CircleCheck, Film, Setting, Star, Tickets, Trophy } from '@element-plus/icons-vue'
import { getOverview } from '../../api/portal'
import { useUserStore } from '../../stores/useUserStore'
import { fileUrl, DEFAULT_AVATAR } from '../../utils/fileUrl'
import { formatMoney } from '../../utils/format'

const router = useRouter()
const store = useUserStore()

const overview = reactive({
  username: '',
  nickname: '',
  avatar: '',
  levelCode: 1,
  levelName: '普通影迷',
  nextLevelName: '',
  nextNeed: null,
  totalSpent: 0,
  orderCount: 0,
  pendingCount: 0,
  paidCount: 0,
  completedCount: 0,
  refundedCount: 0,
  wantCount: 0,
  seenCount: 0,
  commentCount: 0
})

const entries = [
  { title: '我的票夹', desc: '待支付、已支付、已完成与退票记录', icon: Tickets, to: '/my/orders', tone: 'sky' },
  { title: '想看 & 看过', desc: '管理片单，看过影片可直接写评价', icon: Star, to: '/my/watchlist', tone: 'gold' },
  { title: '我的影评', desc: '查看、删除我发过的评价', icon: ChatDotRound, to: '/my/comments', tone: 'mint' },
  { title: '光屿榜单', desc: '票房榜 / 口碑榜 / 期待榜', icon: Trophy, to: '/boards', tone: 'coral' },
  { title: '影院排片', desc: '选城市与门店地址 · 看排片', icon: Film, to: '/cinemas', tone: 'lilac' },
  { title: '个人设置', desc: '头像、昵称、手机号、邮箱与密码', icon: Setting, to: '/profile', tone: 'sky' }
]

const progress = computed(() => {
  const spent = Number(overview.totalSpent || 0)
  if (!overview.nextLevelName) return 100
  // 当前等级门槛与下一等级门槛：普通 <200、银卡 ≥200、金卡 ≥500、黑金 ≥1000
  const thresholds = { 1: 0, 2: 200, 3: 500, 4: 1000 }
  const current = thresholds[Number(overview.levelCode)] ?? 0
  const next = current + Number(overview.nextNeed || 0)
  if (next <= current) return 100
  return Math.min(100, Math.max(8, Math.round(((spent - current) / (next - current)) * 100)))
})

function onAvatarError(e) {
  e.target.src = DEFAULT_AVATAR
}

async function load() {
  try {
    const res = await getOverview()
    Object.assign(overview, res.data || {})
  } catch (e) {
    ElMessage.error('个人信息加载失败，请稍后再试')
  }
}

onMounted(load)
</script>

<style scoped>
.center-page {
  padding: 30px 0 48px;
}

.center-hero {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 26px 32px;
  border-radius: 28px;
  overflow: hidden;
  background:
    radial-gradient(330px 220px at 88% 4%, rgba(255, 232, 188, 0.92), transparent 70%),
    radial-gradient(420px 280px at 4% 100%, rgba(157, 216, 247, 0.74), transparent 72%),
    linear-gradient(135deg, #e2f5ff 0%, #f1fbff 48%, #fff7ea 100%);
  border: 1px solid rgba(255, 255, 255, 0.96);
  box-shadow: 0 20px 52px rgba(90, 150, 188, 0.17);
}

.center-hero::after {
  content: '';
  position: absolute;
  right: 130px;
  top: -72px;
  width: 150px;
  height: 150px;
  border-radius: 50%;
  background: radial-gradient(circle at 40% 35%, #fffdf6, #ffe8b8 58%, #ffd690 100%);
  opacity: 0.5;
  pointer-events: none;
}

.me-left {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: 20px;
  min-width: 0;
  flex: 1;
}

.me-avatar {
  width: 84px;
  height: 84px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
  border: 3px solid #ffffff;
  background: #e7f5fd;
  box-shadow: 0 10px 24px rgba(86, 145, 183, 0.24);
}

.me-info {
  min-width: 0;
  max-width: 520px;
}

.me-name {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 9px;
  font-family: var(--font-serif);
  font-size: 24px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 1px;
}

.level-badge {
  padding: 2px 11px;
  border-radius: 999px;
  font-family: var(--font-sans);
  font-size: 11.5px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.level-badge.lv1 {
  color: #3c7eab;
  background: #e6f4fd;
  border: 1px solid #cfe9f8;
}

.level-badge.lv2 {
  color: #5c6b80;
  background: linear-gradient(135deg, #f2f7fb, #dde9f2);
  border: 1px solid #c9dbe8;
}

.level-badge.lv3 {
  color: #8a5a11;
  background: linear-gradient(135deg, #fff4d9, #ffdfa3);
  border: 1px solid #f2d8a4;
}

.level-badge.lv4 {
  color: #fff;
  background: linear-gradient(135deg, #3c4a58, #232c36);
  border: 1px solid #5a6876;
}

.me-sub {
  margin-top: 6px;
  font-size: 12.5px;
  color: var(--text-3);
}

.level-bar {
  margin-top: 13px;
  height: 6px;
  width: 100%;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.75);
  box-shadow: inset 0 0 0 1px rgba(190, 224, 243, 0.6);
  overflow: hidden;
}

.level-bar-inner {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #8bd0f1, #66b3dd 58%, #f4c375);
  transition: width 0.5s ease;
}

.level-tip {
  margin-top: 8px;
  font-size: 11.5px;
  color: var(--text-2);
}

.edit-btn {
  position: relative;
  z-index: 1;
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.82);
  border-color: #cfe9f8;
  color: var(--brand-dark);
}

.edit-btn:hover {
  background: #fff;
  border-color: #9fd5f2;
  color: var(--brand-dark);
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 14px;
  margin-top: 18px;
}

.stat-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  padding: 17px 10px 15px;
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.96);
  background: rgba(255, 255, 255, 0.86);
  box-shadow: 0 10px 26px rgba(96, 153, 190, 0.1);
  cursor: pointer;
  transition: all 0.2s ease;
}

.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 16px 34px rgba(96, 153, 190, 0.16);
}

.stat-num {
  font-family: var(--font-serif);
  font-size: 26px;
  font-weight: 700;
  line-height: 1.1;
  color: var(--brand-dark);
}

.stat-label {
  font-size: 12.5px;
  color: var(--text-3);
  letter-spacing: 0.5px;
}

.center-section-head {
  margin: 26px 0 14px;
}

.entry-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.entry-card {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 17px 18px;
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.96);
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 10px 28px rgba(96, 153, 190, 0.1);
  backdrop-filter: blur(10px);
  cursor: pointer;
  text-align: left;
  transition: all 0.2s ease;
}

.entry-card:hover {
  transform: translateY(-3px);
  background: rgba(255, 255, 255, 0.96);
  box-shadow: 0 16px 36px rgba(96, 153, 190, 0.16);
}

.entry-icon {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
}

.entry-icon.sky {
  color: #3c7eab;
  background: linear-gradient(140deg, #eaf8ff, #cfeefc);
}

.entry-icon.gold {
  color: #b47a22;
  background: linear-gradient(140deg, #fff8ec, #ffe3b3);
}

.entry-icon.mint {
  color: #2f8e77;
  background: linear-gradient(140deg, #effcf8, #d3f3ea);
}

.entry-icon.coral {
  color: #c26f6f;
  background: linear-gradient(140deg, #fff3f1, #ffdcd8);
}

.entry-icon.lilac {
  color: #6d64b8;
  background: linear-gradient(140deg, #f4f2ff, #e2ddff);
}

.entry-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.entry-body strong {
  font-size: 14.5px;
  color: var(--ink);
  font-weight: 700;
}

.entry-body span {
  font-size: 11.5px;
  color: var(--text-4);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.entry-arrow {
  flex-shrink: 0;
  color: #b7d2e2;
  font-size: 14px;
}

@media (max-width: 900px) {
  .stat-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
  .entry-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}

@media (max-width: 720px) {
  .center-page { padding: 14px 0 34px; }
  .center-hero { flex-direction: column; align-items: flex-start; padding: 20px 16px; border-radius: 22px; gap: 14px; }
  .me-avatar { width: 64px; height: 64px; }
  .me-name { font-size: 19px; letter-spacing: 0.5px; }
  .me-info { max-width: 100%; }
  .edit-btn { width: 100%; }
  .stat-grid { gap: 8px; margin-top: 12px; }
  .stat-card { padding: 12px 6px; border-radius: 16px; }
  .stat-num { font-size: 20px; }
  .stat-label { font-size: 11px; }
  .center-section-head { margin: 20px 0 10px; }
  .entry-grid { grid-template-columns: 1fr; gap: 10px; }
  .entry-card { padding: 13px 14px; border-radius: 16px; }
}
</style>
