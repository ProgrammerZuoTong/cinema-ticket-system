<template>
  <div class="watch-page container">
    <div class="watch-head">
      <div>
        <h1 class="page-title">{{ type === 2 ? '我看过的' : '我的想看' }}</h1>
        <p class="page-sub">{{ type === 2 ? '看过的电影都在这里，标记后可以写评价～' : '把心动的影片先放进片单，开票后随时回来选座～' }}</p>
      </div>
      <span class="watch-total">共 {{ total }} 部</span>
    </div>

    <div class="wl-tabs">
      <button type="button" class="wl-tab" :class="{ active: type === 1 }" @click="switchType(1)">想看</button>
      <button type="button" class="wl-tab" :class="{ active: type === 2 }" @click="switchType(2)">看过</button>
    </div>

    <div v-if="list.length" class="watch-grid">
      <article v-for="item in list" :key="item.id" class="watch-card">
        <div class="poster-wrap" @click="goDetail(item.movieId)">
          <img class="poster" :src="fileUrl(item.poster)" :alt="item.title" @error="onPosterError" />
          <span class="state-tag" :class="item.movieStatus === 1 ? 'on' : 'coming'">
            {{ item.movieStatus === 1 ? '正在热映' : '即将上映' }}
          </span>
        </div>
        <div class="card-body">
          <div class="card-title" :title="item.title" @click="goDetail(item.movieId)">{{ item.title }}</div>
          <div class="card-meta">
            <span class="score" :class="{ 'is-pending': !(Number(item.score || 0) > 0) }">{{ Number(item.score || 0) > 0 ? Number(item.score).toFixed(1) + ' 分' : '暂无评分' }}</span>
            <span class="dot">·</span>
            <span>{{ genreText(item.category) }}</span>
          </div>
          <div class="card-time">{{ type === 2 ? '看过于' : '想看于' }} {{ formatDateTime(item.watchTime, 16) }}</div>
          <div class="card-actions">
            <template v-if="type === 2">
              <el-button v-if="!item.commented" type="primary" size="small" @click="goComment(item)">写评价</el-button>
              <span v-else class="commented-tag">已评价 {{ Number(item.myRating || 0).toFixed(1) }} 分</span>
              <el-button size="small" @click="goDetail(item.movieId)">查看详情</el-button>
              <el-button size="small" class="remove-btn" :loading="removingId === item.movieId" @click="onRemove(item)">取消看过</el-button>
            </template>
            <template v-else>
              <el-button v-if="item.movieStatus === 1" type="primary" size="small" @click="goDetail(item.movieId)">去选座</el-button>
              <el-button v-else size="small" @click="goDetail(item.movieId)">查看详情</el-button>
              <el-button size="small" class="remove-btn" :loading="removingId === item.movieId" @click="onRemove(item)">取消想看</el-button>
            </template>
          </div>
        </div>
      </article>
    </div>

    <div v-else-if="!loading" class="empty-wrap">
      <el-empty :description="type === 2 ? '还没有标记看过的影片，去详情页点「看过」试试～' : '还没有想看的影片，去片单里逛逛吧～'">
        <el-button type="primary" @click="router.push('/movies?status=1')">去挑影片</el-button>
      </el-empty>
    </div>
    <div v-else class="loading-wrap">
      <el-icon class="is-loading"><Loading /></el-icon> 正在整理片单...
    </div>

    <div v-if="total > size" class="pager">
      <el-pagination
        v-model:current-page="page"
        background
        layout="total, prev, pager, next"
        :total="total"
        :page-size="size"
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { getMyWatchlist, removeWatch } from '../../api/portal'
import { fileUrl, DEFAULT_AVATAR } from '../../utils/fileUrl'
import { formatDateTime } from '../../utils/format'

const router = useRouter()
const route = useRoute()
const type = ref(Number(route.query.type) === 2 ? 2 : 1)
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 8
const loading = ref(false)
const removingId = ref(null)

function genreText(category) {
  return String(category || '').split(',').filter(Boolean).join(' / ') || '—'
}

function onPosterError(e) {
  e.target.src = DEFAULT_AVATAR
}

function goDetail(id) {
  router.push(`/movies/${id}`)
}

function goComment(item) {
  router.push({ path: `/movies/${item.movieId}`, query: { comment: '1' } })
}

function switchType(next) {
  if (type.value === next) return
  type.value = next
  page.value = 1
  router.replace({ path: '/my/watchlist', query: next === 2 ? { type: 2 } : {} })
  load()
}

watch(
  () => route.query.type,
  (val) => {
    const next = Number(val) === 2 ? 2 : 1
    if (next !== type.value) {
      type.value = next
      page.value = 1
      load()
    }
  }
)

async function load() {
  loading.value = true
  try {
    const res = await getMyWatchlist({ page: page.value, size, type: type.value })
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

async function onRemove(item) {
  const label = type.value === 2 ? '看过' : '想看'
  try {
    await ElMessageBox.confirm(`确定把《${item.title}》从${label}片单移除吗？`, `取消${label}`, {
      confirmButtonText: '确定移除',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  removingId.value = item.movieId
  try {
    await removeWatch(item.movieId)
    ElMessage.success(`已取消${label}`)
    if (list.value.length === 1 && page.value > 1) page.value -= 1
    await load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    removingId.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.watch-page {
  padding: 34px 0 48px;
}

.watch-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 20px;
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
  color: var(--text-3);
  font-size: 13px;
}

.wl-tabs {
  display: inline-flex;
  gap: 6px;
  padding: 5px;
  margin-bottom: 18px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 8px 22px rgba(96, 153, 190, 0.1);
}

.wl-tab {
  height: 36px;
  padding: 0 22px;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: var(--text-2);
  font-size: 13.5px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.wl-tab:hover {
  color: var(--brand-dark);
}

.wl-tab.active {
  color: #fff;
  font-weight: 600;
  background: linear-gradient(135deg, #86cdf0 0%, #66b3dd 58%, #5aa8d6 100%);
  box-shadow: 0 6px 16px rgba(102, 179, 221, 0.3);
}

.watch-total {
  font-size: 12.5px;
  font-weight: 500;
  color: var(--brand-dark);
  background: rgba(255, 255, 255, 0.78);
  border: 1px solid #d8eefb;
  padding: 6px 14px;
  border-radius: 999px;
  box-shadow: 0 4px 12px rgba(102, 179, 221, 0.1);
}

.watch-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}

.watch-card {
  overflow: hidden;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 10px 28px rgba(96, 153, 190, 0.11);
  backdrop-filter: blur(10px);
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.watch-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 20px 42px rgba(96, 153, 190, 0.18);
}

.poster-wrap {
  position: relative;
  aspect-ratio: 2 / 3;
  cursor: pointer;
  background: #e7f5fd;
}

.poster {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s ease;
}

.watch-card:hover .poster {
  transform: scale(1.03);
}

.state-tag {
  position: absolute;
  left: 11px;
  top: 11px;
  font-size: 11px;
  font-weight: 600;
  padding: 3px 10px;
  border-radius: 999px;
  color: #fff;
  box-shadow: 0 4px 10px rgba(60, 110, 145, 0.2);
}

.state-tag.on {
  background: linear-gradient(135deg, #ffc4a9, #f39d8d);
}

.state-tag.coming {
  background: linear-gradient(135deg, #fff1cf, #ffdda0);
  color: #7a4c0f;
  border: 1px solid rgba(255, 255, 255, 0.75);
}

.card-body {
  padding: 13px 14px 15px;
}

.card-title {
  font-size: 15.5px;
  font-weight: 700;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  cursor: pointer;
  transition: color 0.2s;
}

.card-title:hover {
  color: var(--brand-dark);
}

.card-meta {
  margin-top: 6px;
  font-size: 12px;
  color: var(--text-3);
  display: flex;
  align-items: center;
  gap: 5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-meta .score {
  color: var(--gold-deep);
  font-weight: 700;
}

.card-time {
  margin-top: 5px;
  font-size: 11px;
  color: var(--text-4);
}

.card-actions {
  margin-top: 12px;
  display: flex;
  gap: 8px;
}

.card-actions .el-button {
  margin-left: 0;
  flex: 1;
  border-radius: 999px;
  height: 32px;
}

.remove-btn {
  color: var(--text-2);
  background: #f8fcff;
  border-color: #e0f0fa;
}

.empty-wrap,
.loading-wrap {
  padding: 56px 0;
  text-align: center;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 12px 32px rgba(96, 153, 190, 0.1);
}

.loading-wrap {
  color: var(--text-4);
}

.pager {
  margin-top: 26px;
  display: flex;
  justify-content: center;
}

.card-meta .score.is-pending {
  color: var(--text-4);
  font-weight: 500;
}

@media (max-width: 900px) {
  .watch-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}

@media (max-width: 720px) {
  .watch-page { padding: 18px 0 34px; }
  .watch-head { align-items: flex-start; flex-direction: column; gap: 8px; margin-bottom: 14px; }
  .page-title { font-size: 22px; letter-spacing: 1px; }
  .watch-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
  .watch-card { border-radius: 18px; }
  .card-body { padding: 10px 10px 12px; }
  .card-title { font-size: 14px; }
  .card-actions { gap: 6px; }
  .card-actions .el-button { padding: 0 8px; font-size: 12px; height: 30px; }
}
</style>
