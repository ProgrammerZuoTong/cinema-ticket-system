<template>
  <div class="boards-page container">
    <div class="boards-head">
      <div>
        <p class="page-eyebrow">GUANGYU CHARTS</p>
        <h1 class="page-title">光屿榜单</h1>
        <p class="page-sub">看看大家正在为什么买单、打高分、点想看</p>
      </div>
      <span class="update-tip">实时统计 · 订单 / 评分 / 想看</span>
    </div>

    <div class="board-tabs">
      <button
        v-for="t in tabs"
        :key="t.key"
        type="button"
        class="board-tab"
        :class="{ active: active === t.key }"
        @click="switchTab(t.key)"
      >
        <span class="tab-label">{{ t.label }}</span>
        <span class="tab-desc">{{ t.desc }}</span>
      </button>
    </div>

    <div class="board-card" v-loading="loading">
      <ul v-if="list.length" class="board-list">
        <li v-for="(item, i) in list" :key="item.movieId" class="board-row" @click="go(item.movieId)">
          <span class="rank" :class="i < 3 ? 'is-top top-' + (i + 1) : ''">{{ i + 1 }}</span>
          <img class="b-poster" :src="fileUrl(item.poster)" :alt="item.title" @error="onPosterError" />
          <div class="b-info">
            <div class="b-title-row">
              <strong class="b-title">{{ item.title }}</strong>
              <span v-if="item.status === 0" class="coming-tag">待映</span>
            </div>
            <div class="b-meta">{{ genreText(item.category) }} · {{ item.duration }} 分钟 · {{ item.releaseDate }} 上映</div>
            <div class="b-sub">
              <span>想看 {{ item.wantCount || 0 }} 人</span>
              <span class="dot">·</span>
              <span>{{ Number(item.score || 0) > 0 ? Number(item.score).toFixed(1) + ' 分' : '暂无评分' }}</span>
            </div>
          </div>
          <div class="b-metric">
            <span class="metric-val">{{ metricValue(item) }}</span>
            <span class="metric-label">{{ activeTab.metricLabel }}</span>
          </div>
          <el-button class="go-btn" round size="small" @click.stop="go(item.movieId)">
            {{ item.status === 1 ? '去购票' : '看详情' }}
          </el-button>
        </li>
      </ul>
      <el-empty v-else-if="!loading" description="暂无榜单数据" :image-size="110" />
    </div>

    <p class="board-note">
      票房榜按已支付 / 已完成订单累计金额统计；口碑榜按影片综合评分；期待榜按想看人数。数据随订单与片单实时变化。
    </p>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getBoards } from '../../api/portal'
import { fileUrl, DEFAULT_AVATAR } from '../../utils/fileUrl'
import { formatMoney } from '../../utils/format'

const router = useRouter()
const route = useRoute()

const tabs = [
  { key: 'boxoffice', label: '票房榜', desc: '累计票房', metricLabel: '累计票房' },
  { key: 'rating', label: '口碑榜', desc: '综合评分', metricLabel: '综合评分' },
  { key: 'want', label: '期待榜', desc: '想看人数', metricLabel: '想看人数' }
]
const validTypes = tabs.map((t) => t.key)
const active = ref(validTypes.includes(route.query.type) ? route.query.type : 'boxoffice')
const list = ref([])
const loading = ref(false)

const activeTab = computed(() => tabs.find((t) => t.key === active.value) || tabs[0])

function genreText(category) {
  return String(category || '').split(',').filter(Boolean).join(' / ') || '—'
}

function metricValue(item) {
  if (active.value === 'boxoffice') return '¥' + formatMoney(item.boxOffice || 0)
  if (active.value === 'want') return (item.wantCount || 0) + ' 人'
  return Number(item.score || 0) > 0 ? Number(item.score).toFixed(1) + ' 分' : '暂无评分'
}

function onPosterError(e) {
  e.target.src = DEFAULT_AVATAR
}

function go(id) {
  router.push(`/movies/${id}`)
}

async function load() {
  loading.value = true
  try {
    const res = await getBoards(active.value)
    list.value = res.data || []
  } catch (e) {
    list.value = []
    ElMessage.error('榜单加载失败，请稍后再试')
  } finally {
    loading.value = false
  }
}

function switchTab(key) {
  if (active.value === key) return
  router.replace({ path: '/boards', query: { type: key } })
}

watch(
  () => route.query.type,
  (val) => {
    const next = validTypes.includes(val) ? val : 'boxoffice'
    if (next === active.value) return
    active.value = next
    load()
  }
)

onMounted(load)
</script>

<style scoped>
.boards-page {
  padding: 34px 0 52px;
}

.boards-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 20px;
}

.page-eyebrow {
  margin: 0 0 6px;
  font-size: 10.5px;
  font-weight: 600;
  letter-spacing: 3px;
  color: var(--brand-dark);
}

.page-title {
  margin: 0 0 6px;
  font-family: var(--font-serif);
  font-size: 28px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 2px;
}

.page-sub {
  margin: 0;
  font-size: 13px;
  color: var(--text-3);
}

.update-tip {
  flex-shrink: 0;
  padding: 6px 14px;
  border-radius: 999px;
  font-size: 12px;
  color: var(--brand-dark);
  background: rgba(255, 255, 255, 0.78);
  border: 1px solid #d8eefb;
  box-shadow: 0 4px 12px rgba(102, 179, 221, 0.1);
}

.board-tabs {
  display: flex;
  gap: 10px;
  margin-bottom: 18px;
}

.board-tab {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 3px;
  padding: 14px 20px;
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.95);
  background: rgba(255, 255, 255, 0.68);
  cursor: pointer;
  box-shadow: 0 8px 22px rgba(96, 153, 190, 0.08);
  transition: all 0.2s ease;
  text-align: left;
}

.board-tab:hover {
  transform: translateY(-2px);
  background: rgba(255, 255, 255, 0.92);
}

.board-tab.active {
  background: linear-gradient(135deg, #e8f7ff 0%, #f4fcff 52%, #fff7ea 100%);
  border-color: #b7e0f5;
  box-shadow: 0 12px 28px rgba(102, 179, 221, 0.18), inset 0 0 0 1px rgba(255, 255, 255, 0.8);
}

.tab-label {
  font-family: var(--font-serif);
  font-size: 18px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 1px;
}

.board-tab.active .tab-label {
  color: var(--brand-dark);
}

.tab-desc {
  font-size: 11.5px;
  color: var(--text-4);
  letter-spacing: 0.5px;
}

.board-card {
  min-height: 280px;
  padding: 8px 18px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.84);
  border: 1px solid rgba(255, 255, 255, 0.96);
  box-shadow: 0 14px 38px rgba(96, 153, 190, 0.12);
  backdrop-filter: blur(12px);
}

.board-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 4px;
  border-bottom: 1px dashed #e1f1fb;
  cursor: pointer;
  transition: background 0.18s ease;
}

.board-row:last-child {
  border-bottom: none;
}

.board-row:hover {
  background: rgba(244, 251, 255, 0.7);
}

.rank {
  width: 32px;
  height: 32px;
  flex-shrink: 0;
  border-radius: 11px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-serif);
  font-size: 15px;
  font-weight: 700;
  color: var(--text-3);
  background: #f1f9fe;
}

.rank.is-top {
  color: #fff;
  box-shadow: 0 6px 14px rgba(96, 153, 190, 0.2);
}

.rank.top-1 {
  background: linear-gradient(140deg, #ffd58f, #f0a64a);
  color: #6b3f08;
}

.rank.top-2 {
  background: linear-gradient(140deg, #e3eff7, #b9cfdd);
  color: #40566a;
}

.rank.top-3 {
  background: linear-gradient(140deg, #f8d3b8, #e5a67e);
  color: #6e3b1c;
}

.b-poster {
  width: 52px;
  height: 74px;
  border-radius: 10px;
  object-fit: cover;
  flex-shrink: 0;
  background: #e7f5fd;
  box-shadow: 0 6px 14px rgba(80, 130, 165, 0.18);
}

.b-info {
  flex: 1;
  min-width: 0;
}

.b-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.b-title {
  font-size: 15.5px;
  font-weight: 700;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.18s;
}

.board-row:hover .b-title {
  color: var(--brand-dark);
}

.coming-tag {
  flex-shrink: 0;
  padding: 1px 8px;
  border-radius: 999px;
  font-size: 10.5px;
  color: var(--gold-deep);
  background: var(--gold-soft);
  border: 1px solid #f3ddb7;
}

.b-meta {
  margin-top: 5px;
  font-size: 12px;
  color: var(--text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.b-sub {
  margin-top: 6px;
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11.5px;
  color: var(--text-4);
}

.b-sub .dot {
  color: #c3d8e5;
}

.b-metric {
  width: 128px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 3px;
}

.metric-val {
  font-family: var(--font-serif);
  font-size: 19px;
  font-weight: 700;
  color: var(--brand-dark);
  letter-spacing: 0.3px;
}

.metric-label {
  font-size: 11px;
  color: var(--text-4);
  letter-spacing: 0.5px;
}

.go-btn {
  flex-shrink: 0;
  height: 32px;
  padding: 0 16px;
}

.board-note {
  margin: 16px 2px 0;
  font-size: 12px;
  color: var(--text-4);
  text-align: center;
  letter-spacing: 0.3px;
}

@media (max-width: 720px) {
  .boards-page { padding: 18px 0 34px; }
  .boards-head { flex-direction: column; align-items: flex-start; gap: 10px; margin-bottom: 14px; }
  .page-title { font-size: 22px; letter-spacing: 1px; }
  .update-tip { font-size: 11px; padding: 4px 11px; }
  .board-tabs { gap: 8px; margin-bottom: 14px; }
  .board-tab { padding: 10px 12px; border-radius: 16px; }
  .tab-label { font-size: 15px; letter-spacing: 0.3px; }
  .tab-desc { font-size: 10.5px; }
  .board-card { padding: 4px 10px; border-radius: 18px; }
  .board-row { gap: 10px; padding: 12px 2px; }
  .rank { width: 26px; height: 26px; border-radius: 8px; font-size: 13px; }
  .b-poster { width: 44px; height: 63px; border-radius: 8px; }
  .b-title { font-size: 14px; }
  .b-meta { font-size: 11px; }
  .b-sub { font-size: 10.5px; flex-wrap: wrap; }
  .b-metric { width: auto; align-items: flex-end; }
  .metric-val { font-size: 15px; }
  .metric-label { display: none; }
  .go-btn { display: none; }
}
</style>
