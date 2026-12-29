<template>
  <div v-if="movie" class="movie-detail">
    <!-- 顶部晨光海面玻璃横幅（浅海蓝 + 暖光金） -->
    <div class="container">
    <section class="hero">
      <div class="hero-bg" :style="{ backgroundImage: `url(${fileUrl(movie.poster)})` }"></div>
      <div class="hero-mask"></div>
      <div class="hero-inner">
        <img class="hero-poster" :src="fileUrl(movie.poster)" :alt="movie.title" />
        <div class="hero-info">
          <h1 class="hero-title">{{ movie.title }}</h1>
          <div class="hero-original">{{ movie.originalTitle }}</div>

          <div class="score-row">
            <template v-if="Number(movie.score) > 0">
              <span class="big-score">{{ Number(movie.score).toFixed(1) }}</span>
              <el-rate :model-value="Number(movie.score) / 2" disabled allow-half class="hero-rate" />
            </template>
            <template v-else>
              <span class="big-score is-pending">待映</span>
              <span class="pending-note">暂无评分 · 敬请期待</span>
            </template>
            <span class="comment-count">{{ movie.commentCount || 0 }}人评价</span>
          </div>

          <div class="tag-row">
            <span v-for="c in genreList" :key="c" class="genre-tag">{{ c }}</span>
            <span class="status-tag" :class="movie.status === 1 ? 'on' : 'coming'">{{ movie.status === 1 ? '正在热映' : '即将上映' }}</span>
          </div>

          <div class="meta-grid">
            <div class="meta-item"><span class="meta-label">导演</span><span class="meta-value">{{ movie.director || '—' }}</span></div>
            <div class="meta-item"><span class="meta-label">主演</span><span class="meta-value" :title="movie.actors">{{ actorText }}</span></div>
            <div class="meta-item"><span class="meta-label">片长</span><span class="meta-value">{{ movie.duration }} 分钟</span></div>
            <div class="meta-item"><span class="meta-label">语言</span><span class="meta-value">{{ movie.language || '—' }}</span></div>
            <div class="meta-item"><span class="meta-label">地区</span><span class="meta-value">{{ movie.region || '—' }}</span></div>
            <div class="meta-item"><span class="meta-label">上映</span><span class="meta-value">{{ movie.releaseDate }}</span></div>
          </div>

          <div class="hero-actions">
            <el-button type="primary" class="buy-btn" :icon="Ticket" @click="scrollToSchedule">
              {{ movie.status === 1 ? '立即购票' : '敬请期待' }}
            </el-button>
            <el-button
              class="watch-btn"
              :class="{ 'is-watched': watched }"
              :icon="watched ? StarFilled : Star"
              :loading="watchLoading"
              @click="toggleWatch"
            >
              {{ watched ? '已想看' : '想看' }}<span v-if="watchCount !== null" class="watch-count">{{ watchCount }}</span>
            </el-button>
            <el-button
              class="seen-btn"
              :class="{ 'is-seen': seen }"
              :icon="seen ? CircleCheckFilled : CircleCheck"
              :loading="seenLoading"
              @click="toggleSeen"
            >
              {{ seen ? '已看过' : '看过' }}<span v-if="seenCount !== null" class="watch-count">{{ seenCount }}</span>
            </el-button>
          </div>
        </div>
      </div>
    </section>
    </div>

    <div class="container detail-body">
      <!-- 剧情简介 -->
      <section class="block">
        <h2 class="bar-title">剧情简介</h2>
        <p class="desc">{{ movie.description || '暂无简介' }}</p>
      </section>

      <!-- 选择场次 -->
      <section id="schedule-section" class="block">
        <h2 class="bar-title">选择场次</h2>
        <div class="venue-bar">
          <div class="venue-bar-main">
            <el-icon class="venue-bar-pin"><Location /></el-icon>
            <div class="venue-bar-text">
            <strong>{{ region.venue?.name || '—' }}</strong>
              <span>{{ region.cityName }}{{ region.venue?.district ? ' · ' + region.venue.district : '' }}{{ region.venue?.address ? ' · ' + region.venue.address : '' }}</span>
            </div>
          </div>
          <router-link to="/cinemas" class="venue-change">更换影院 / 地址</router-link>
        </div>
        <div class="date-tabs">
          <button
            v-for="tab in dateTabs"
            :key="tab.value"
            type="button"
            class="date-tab"
            :class="{ active: activeDate === tab.value }"
            @click="selectDate(tab.value)"
          >
            <span class="tab-top">{{ tab.top }}</span>
            <span class="tab-bottom">{{ tab.bottom }}</span>
          </button>
        </div>

        <div v-if="schedules.length" class="show-list">
          <div v-for="s in schedules" :key="s.id" class="show-card" :class="{ 'is-ended': s.status === 2 }">
            <div class="show-time">{{ formatDateTime(s.startTime, 16).slice(11, 16) }}</div>
            <div class="show-hall">
              <span class="hall-name">{{ s.hallName }}</span>
              <span class="hall-type">{{ s.hallType }}</span>
            </div>
            <span class="version-pill">{{ s.version }}</span>
            <div class="show-spacer"></div>
            <span v-if="s.status === 2" class="show-remain">已结束</span>
            <span v-else-if="s.remainSeats <= 0" class="show-remain">已售罄</span>
            <span v-else class="show-remain">余 {{ s.remainSeats }} 座</span>
            <span class="show-price">¥{{ formatMoney(s.price) }}</span>
            <el-button type="primary" class="show-btn" :disabled="s.status === 2 || s.remainSeats <= 0" @click="chooseSchedule(s)">
              {{ s.status === 2 ? '已结束' : (s.remainSeats <= 0 ? '已售罄' : '选座购票') }}
            </el-button>
          </div>
        </div>
        <div v-else-if="!loadingSchedules" class="schedule-empty">
          <el-empty description="该日期暂无排片" :image-size="110" />
        </div>
        <div v-else class="schedule-loading">
          <el-icon class="is-loading"><Loading /></el-icon> 正在查询场次...
        </div>
      </section>

      <!-- 观众评价 -->
      <section id="comment-section" class="block comments-block">
        <h2 class="bar-title">观众评价 <span class="count">({{ commentTotal }})</span></h2>

        <!-- 写评价入口：登录后标记看过 / 购票观影即可评价 -->
        <div v-if="!store.isLogin" class="review-cta">
          <div class="cta-text">
            <strong>看过这部电影？</strong>
            <span>登录后即可打分、写评价</span>
          </div>
          <el-button type="primary" round @click="goLoginForReview">登录后写评价</el-button>
        </div>
        <div v-else-if="commented && commentCount >= commentMax" class="review-cta is-done">
          <div class="cta-text">
            <strong>你已评价 {{ commentCount }} 次《{{ movie.title }}》，已达上限</strong>
            <span>每人每部最多 {{ commentMax }} 条 · 可在「我的影评」删除后再评价</span>
          </div>
          <el-button round @click="router.push('/my/comments')">我的影评</el-button>
        </div>
        <template v-else>
          <div v-if="!reviewOpen" class="review-cta">
            <div class="cta-text">
              <strong>{{ commented ? '继续写一条追评' : (canComment ? '看过这部电影？来写个评价吧' : '标记「看过」即可写评价') }}</strong>
              <span>{{ commented ? `已评价 ${commentCount} 次，最多 ${commentMax} 次` : (canComment ? '打 1~10 分，分享你的观影感受（支持追评）' : '已购票观影可直接评价；没买票也可以先标记看过') }}</span>
            </div>
            <el-button type="primary" round class="review-open-btn" :loading="seenLoading" @click="openReview">
              {{ commented ? '写追评' : (canComment ? '写评价' : '标记看过并评价') }}
            </el-button>
          </div>
          <div v-else class="review-form">
            <div class="review-row">
              <span class="review-label">我的评分</span>
              <el-rate v-model="reviewForm.rate" allow-half size="large" />
              <span v-if="reviewForm.rate > 0" class="review-score-preview">{{ reviewForm.rate * 2 }} 分</span>
            </div>
            <el-input
              v-model="reviewForm.content"
              type="textarea"
              :rows="4"
              maxlength="500"
              show-word-limit
              resize="none"
              placeholder="写下你对这部电影的感受..."
              class="review-textarea"
            />
            <div class="review-actions">
              <el-button round @click="reviewOpen = false">收起</el-button>
              <el-button type="primary" round :loading="submitting" @click="submitReview">发布评价</el-button>
            </div>
          </div>
        </template>

        <div v-if="comments.length" class="comment-list">
          <div v-for="c in comments" :key="c.id" class="comment-item">
            <img class="c-avatar" :src="fileUrl(c.avatar)" @error="onAvatarError" alt="头像" />
            <div class="c-body">
              <div class="c-head">
                <span class="c-name">{{ c.nickname || '匿名影迷' }}</span>
                <span class="c-badge" :class="c.purchased ? 'is-buy' : 'is-seen'">{{ c.purchased ? '购票观影' : '看过' }}</span>
                <el-rate :model-value="Number(c.rating) / 2" disabled allow-half size="small" class="c-rate" />
                <span class="c-score">{{ formatMoney(c.rating) }}分</span>
                <span class="c-date">{{ formatDateTime(c.createTime, 16) }}</span>
              </div>
              <p class="c-content">{{ c.content }}</p>
            </div>
          </div>
        </div>
        <div v-else class="comment-empty">
          <el-empty description="还没有人评价，快来抢沙发吧~" :image-size="80" />
        </div>
      </section>
    </div>
  </div>
  <div v-else-if="movieError" class="container detail-state">
    <el-result icon="warning" title="影片不存在或已下架" sub-title="换一部电影看看吧～">
      <template #extra>
        <el-button type="primary" @click="router.push('/movies')">去全部电影</el-button>
      </template>
    </el-result>
  </div>
  <div v-else class="container detail-state">
    <el-skeleton :rows="8" animated />
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Ticket, Loading, Star, StarFilled, CircleCheck, CircleCheckFilled, Location } from '@element-plus/icons-vue'
import { getMovieDetail, getMovieComments, getSchedules, addComment, getWatchState, addWatch, markSeen, removeWatch } from '../../api/portal'
import { useUserStore } from '../../stores/useUserStore'
import { useRegionStore } from '../../stores/useRegionStore'
import { fileUrl, DEFAULT_AVATAR } from '../../utils/fileUrl'
import { buildDateTabs, formatDateTime, formatMoney } from '../../utils/format'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const region = useRegionStore()

const movie = ref(null)
const movieError = ref(false)
const comments = ref([])
const commentTotal = ref(0)
const schedules = ref([])
const loadingSchedules = ref(false)
const dateTabs = ref(buildDateTabs(7))
const activeDate = ref(dateTabs.value[0].value)
const submitting = ref(false)
const reviewForm = reactive({ rate: 0, content: '' })
const watched = ref(false)
const watchCount = ref(null)
const watchLoading = ref(false)
const seen = ref(false)
const seenCount = ref(null)
const seenLoading = ref(false)
const commented = ref(false)
const commentCount = ref(0)
const commentMax = ref(3)
const myRating = ref(null)
const canComment = ref(false)
const reviewOpen = ref(false)

const genreList = computed(() => (movie.value?.category || '').split(',').filter(Boolean))
const actorText = computed(() => (movie.value?.actors || '').split(/[,，]/).filter(Boolean).join(' / ') || '—')

function onAvatarError(e) {
  e.target.src = DEFAULT_AVATAR
}

async function loadMovie() {
  movieError.value = false
  try {
    const res = await getMovieDetail(route.params.id)
    movie.value = res.data
  } catch (e) {
    movie.value = null
    movieError.value = true
  }
}

function applyMarkState(d) {
  if (!d) return
  watched.value = !!d.watched
  seen.value = !!d.seen
  watchCount.value = d.watchCount ?? 0
  seenCount.value = d.seenCount ?? 0
  commented.value = !!d.commented
  commentCount.value = Number(d.commentCount || 0)
  commentMax.value = Number(d.commentMax || 3)
  myRating.value = d.myRating ?? null
  canComment.value = !!d.canComment
}

function resetMarkState() {
  watched.value = false
  seen.value = false
  watchCount.value = null
  seenCount.value = null
  commented.value = false
  commentCount.value = 0
  myRating.value = null
  canComment.value = false
  reviewOpen.value = false
}

async function loadWatchState() {
  if (!store.isLogin) {
    resetMarkState()
    return
  }
  try {
    const res = await getWatchState(route.params.id)
    applyMarkState(res.data)
    // 仅在首次进入时按 ?comment=1 自动展开；提交后刷新状态不再自动弹开
    if (!autoOpenedFromQuery && route.query.comment === '1' && canComment.value) {
      autoOpenedFromQuery = true
      reviewOpen.value = true
    }
  } catch (e) {
    resetMarkState()
  }
}

let autoOpenedFromQuery = false

function goLoginForReview() {
  ElMessage.warning('登录后即可打分、写评价')
  router.push({ path: '/login', query: { redirect: route.fullPath } })
}

async function toggleSeen() {
  if (!store.isLogin) {
    ElMessage.warning('登录后即可标记看过并写评价')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (seenLoading.value) return
  seenLoading.value = true
  const wasSeen = seen.value
  try {
    const res = wasSeen ? await removeWatch(route.params.id) : await markSeen(route.params.id)
    applyMarkState(res.data)
    if (wasSeen) {
      ElMessage.success('已取消看过')
    } else {
      ElMessage.success('已标记看过，可以写评价啦')
      if (canComment.value) reviewOpen.value = true
    }
  } catch (e) {
    // 拦截器已提示
  } finally {
    seenLoading.value = false
  }
}

async function openReview() {
  if (!store.isLogin) {
    goLoginForReview()
    return
  }
  if (!canComment.value) {
    if (commentCount.value >= commentMax.value) {
      ElMessage.warning(`已达到评价上限（${commentMax.value} 条），可先删除原评价`)
      return
    }
    if (seen.value) {
      ElMessage.warning('当前不满足评价条件，请购票观影或重新标记看过')
      return
    }
    if (seenLoading.value) return
    seenLoading.value = true
    try {
      const res = await markSeen(route.params.id)
      applyMarkState(res.data)
      ElMessage.success('已标记看过，可以写评价啦')
    } catch (e) {
      return
    } finally {
      seenLoading.value = false
    }
  }
  if (canComment.value) reviewOpen.value = true
}

async function toggleWatch() {
  if (!store.isLogin) {
    ElMessage.warning('登录后即可加入想看片单')
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  if (watchLoading.value) return
  watchLoading.value = true
  try {
    const res = watched.value ? await removeWatch(route.params.id) : await addWatch(route.params.id)
    applyMarkState(res.data)
    ElMessage.success(watched.value ? '已加入想看片单' : '已取消想看')
  } catch (e) {
    // 拦截器已提示
  } finally {
    watchLoading.value = false
  }
}

async function loadComments() {
  try {
    const res = await getMovieComments(route.params.id, { page: 1, size: 20 })
    comments.value = res.data.records || []
    commentTotal.value = res.data.total || 0
  } catch (e) {
    // ignore
  }
}

async function loadSchedules() {
  loadingSchedules.value = true
  try {
    const res = await getSchedules(route.params.id, activeDate.value, region.venueId || undefined)
    schedules.value = res.data || []
  } catch (e) {
    schedules.value = []
  } finally {
    loadingSchedules.value = false
  }
}

function selectDate(val) {
  if (activeDate.value === val) return
  activeDate.value = val
  loadSchedules()
}

function scrollToSchedule() {
  if (movie.value?.status !== 1) {
    ElMessage.info('影片尚未上映，敬请期待')
    return
  }
  const el = document.getElementById('schedule-section')
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function chooseSchedule(s) {
  if (!store.isLogin) {
    ElMessage.warning('请先登录后再选座购票')
    // 登录成功后直接回到该场次选座页
    router.push({ path: '/login', query: { redirect: `/seats/${s.id}` } })
    return
  }
  router.push(`/seats/${s.id}`)
}

async function submitReview() {
  if (!reviewForm.rate || reviewForm.rate <= 0) {
    ElMessage.warning('请先点击星星为电影打分')
    return
  }
  if (!reviewForm.content.trim()) {
    ElMessage.warning('写下你的观影感受吧')
    return
  }
  if (reviewForm.content.trim().length > 500) {
    ElMessage.warning('评论内容不能超过 500 个字符')
    return
  }
  submitting.value = true
  try {
    // 后端按“当前用户 + 当前电影”匹配已完成订单，无需传订单号
    const myScore = reviewForm.rate * 2
    await addComment(route.params.id, {
      rating: myScore,
      content: reviewForm.content.trim()
    })
    ElMessage.success('评价发布成功')
    reviewForm.rate = 0
    reviewForm.content = ''
    reviewOpen.value = false
    // 重新拉取评价资格与条数，支持继续写追评
    await Promise.all([loadMovie(), loadComments(), loadWatchState()])
    if (route.query.comment) {
      router.replace({ path: `/movies/${route.params.id}` })
    }
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

async function scrollToCommentsIfNeeded() {
  if (route.query.comment === '1') {
    await nextTick()
    setTimeout(() => {
      const el = document.getElementById('comment-section')
      if (el) el.scrollIntoView({ behavior: 'smooth', block: 'start' })
    }, 350)
  }
}

function resetAndLoad() {
  autoOpenedFromQuery = false
  movie.value = null
  movieError.value = false
  comments.value = []
  commentTotal.value = 0
  schedules.value = []
  reviewForm.rate = 0
  reviewForm.content = ''
  reviewOpen.value = false
  resetMarkState()
  activeDate.value = dateTabs.value[0].value
  loadMovie()
  loadComments()
  loadSchedules()
  loadWatchState()
  scrollToCommentsIfNeeded()
}

watch(
  () => route.params.id,
  (val, old) => {
    if (val && val !== old) resetAndLoad()
  }
)

let venueReady = false
watch(
  () => region.venueId,
  (id) => {
    // region.init() 期间的变化由 onMounted 统一处理，避免重复请求
    if (id && venueReady) loadSchedules()
  }
)

/** 跨天时刷新 7 天日期 Tab，避免把“今天”请求成昨天 */
function refreshDateTabs() {
  const tabs = buildDateTabs(7)
  const current = activeDate.value
  dateTabs.value = tabs
  if (!tabs.some((t) => t.value === current)) {
    activeDate.value = tabs[0].value
  }
}

function onVisibilityChange() {
  if (document.visibilityState === 'visible') {
    refreshDateTabs()
    loadSchedules()
  }
}

onMounted(async () => {
  document.addEventListener('visibilitychange', onVisibilityChange)
  loadMovie()
  loadComments()
  loadWatchState()
  scrollToCommentsIfNeeded()
  // 先定位到当前城市门店，再按门店查场次，避免先按默认门店多查一次
  await region.init()
  venueReady = true
  refreshDateTabs()
  await loadSchedules()
})

onBeforeUnmount(() => {
  document.removeEventListener('visibilitychange', onVisibilityChange)
})
</script>

<style scoped>
.movie-detail {
  padding: 22px 0 12px;
}

/* 顶部：晨光海面玻璃卡片 */
.hero {
  position: relative;
  border-radius: 28px;
  overflow: hidden;
  background: linear-gradient(135deg, #e4f5ff 0%, #f2fbff 45%, #fff6e9 100%);
  border: 1px solid rgba(255, 255, 255, 0.96);
  box-shadow: 0 22px 58px rgba(86, 146, 185, 0.19), inset 0 1px 0 #fff;
}

.hero-bg {
  position: absolute;
  inset: -50px;
  background-size: cover;
  background-position: center 28%;
  filter: blur(54px) saturate(1.15) brightness(1.18);
  opacity: 0.36;
  transform: scale(1.2);
}

.hero-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(104deg, rgba(247, 253, 255, 0.95) 0%, rgba(242, 251, 255, 0.86) 44%, rgba(255, 251, 244, 0.58) 100%);
}

.hero-inner {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 32px;
  padding: 30px 38px;
}

.hero-poster {
  width: 192px;
  height: 288px;
  border-radius: 20px;
  object-fit: cover;
  flex-shrink: 0;
  border: 4px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 20px 44px rgba(74, 133, 172, 0.28), 0 0 0 1px rgba(190, 225, 246, 0.6);
  background: #e4f4fd;
  transform: rotate(-1.5deg);
}

.hero-info {
  flex: 1;
  min-width: 0;
}

.hero-title {
  margin: 0;
  font-family: var(--font-serif);
  font-size: 36px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.25;
  letter-spacing: 2.5px;
}

.hero-original {
  margin-top: 5px;
  font-size: 13px;
  color: var(--text-3);
  letter-spacing: 0.6px;
}

.score-row {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-top: 14px;
  flex-wrap: wrap;
}

.big-score {
  font-family: var(--font-serif);
  font-size: 40px;
  font-weight: 700;
  line-height: 1;
  color: var(--gold-deep);
  letter-spacing: -0.5px;
}

.hero-rate :deep(.el-rate__icon) {
  font-size: 19px;
  margin-right: 2px;
}

.comment-count {
  font-size: 13px;
  color: var(--text-3);
  margin-left: 2px;
}

.tag-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
  flex-wrap: wrap;
}

.genre-tag {
  padding: 3px 13px;
  border-radius: 999px;
  font-size: 12px;
  color: var(--brand-dark);
  background: rgba(234, 247, 255, 0.92);
  border: 1px solid #d2ebf9;
}

.status-tag {
  padding: 3px 12px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 500;
}

.status-tag.on {
  color: #2e8b74;
  background: var(--mint-soft);
  border: 1px solid #c9efe4;
}

.status-tag.coming {
  color: var(--gold-deep);
  background: var(--gold-soft);
  border: 1px solid #f3ddb7;
}

.meta-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 9px 16px;
  margin-top: 18px;
  padding: 13px 16px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(255, 255, 255, 0.9);
}

.meta-item {
  display: flex;
  align-items: baseline;
  gap: 6px;
  min-width: 0;
  font-size: 13px;
}

.meta-label {
  color: var(--text-4);
  flex-shrink: 0;
  width: 30px;
}

.meta-value {
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 20px;
  flex-wrap: wrap;
}

.buy-btn {
  height: 46px;
  padding: 0 34px;
  border-radius: 999px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.6px;
}

.watch-btn {
  height: 46px;
  padding: 0 20px;
  border-radius: 999px;
  border: 1px solid #cfe9f8;
  background: rgba(255, 255, 255, 0.82);
  color: var(--text-2);
  backdrop-filter: blur(8px);
  box-shadow: 0 6px 16px rgba(96, 153, 190, 0.1);
}

.watch-btn:hover,
.watch-btn:focus {
  border-color: var(--gold);
  color: var(--gold-deep);
  background: var(--gold-soft);
}

.watch-btn.is-watched {
  border-color: #f0cb96;
  background: linear-gradient(135deg, #fff8ec, #ffefd6);
  color: var(--gold-deep);
  font-weight: 600;
}

.watch-count {
  margin-left: 5px;
  font-size: 12px;
  opacity: 0.8;
}

/* 正文区块：白瓷玻璃卡片 */
.detail-body {
  padding-top: 22px;
}

.block {
  margin-bottom: 20px;
  padding: 24px 28px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.78);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 12px 34px rgba(96, 153, 190, 0.1);
  backdrop-filter: blur(10px);
  scroll-margin-top: 92px;
}

.desc {
  margin: 14px 0 0;
  font-size: 14.5px;
  line-height: 1.95;
  color: var(--text-2);
}

/* 场次 */
.venue-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
  padding: 11px 15px;
  border-radius: 16px;
  background: linear-gradient(135deg, #f4fbff 0%, #eef9ff 100%);
  border: 1px solid #ddeffb;
}

.venue-bar-main {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.venue-bar-pin {
  flex-shrink: 0;
  font-size: 16px;
  color: var(--brand);
}

.venue-bar-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.venue-bar-text strong {
  font-size: 13.5px;
  color: var(--ink);
}

.venue-bar-text span {
  font-size: 11.5px;
  color: var(--text-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.venue-change {
  flex-shrink: 0;
  padding: 5px 12px;
  border-radius: 999px;
  border: 1px solid rgba(160, 214, 244, 0.85);
  background: #fff;
  color: var(--brand-dark);
  font-size: 12px;
  transition: all 0.2s ease;
}

.venue-change:hover {
  background: var(--brand-soft);
  border-color: #9fd5f2;
}

.date-tabs {
  display: flex;
  gap: 9px;
  margin-top: 16px;
  overflow-x: auto;
  padding-bottom: 4px;
}

.date-tab {
  width: 82px;
  flex-shrink: 0;
  padding: 8px 0 7px;
  border-radius: 14px;
  border: 1px solid #e3f1fb;
  background: rgba(255, 255, 255, 0.82);
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  transition: all 0.2s ease;
}

.date-tab .tab-top {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-2);
}

.date-tab .tab-bottom {
  font-size: 11px;
  color: var(--text-4);
}

.date-tab:hover {
  border-color: #b3dff4;
  background: #fff;
  transform: translateY(-1px);
}

.date-tab.active {
  border-color: transparent;
  background: linear-gradient(135deg, #8bcdf0 0%, #66b3dd 100%);
  box-shadow: 0 8px 18px rgba(102, 179, 221, 0.3);
}

.date-tab.active .tab-top,
.date-tab.active .tab-bottom {
  color: #fff;
}

.show-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 16px;
}

.show-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 18px;
  border-radius: 18px;
  background: linear-gradient(135deg, #f9fdff 0%, #f3fbff 100%);
  border: 1px solid #e4f3fc;
  transition: all 0.2s ease;
}

.show-card:hover {
  border-color: #bfe3f6;
  background: #ffffff;
  box-shadow: 0 10px 24px rgba(96, 153, 190, 0.12);
  transform: translateY(-1px);
}

.show-card.is-ended {
  opacity: 0.55;
  filter: grayscale(0.35);
}

.show-time {
  width: 70px;
  font-family: var(--font-serif);
  font-size: 22px;
  font-weight: 700;
  color: var(--ink);
  flex-shrink: 0;
  letter-spacing: 0.5px;
}

.show-hall {
  width: 100px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.hall-name {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink);
}

.hall-type {
  font-size: 11.5px;
  color: var(--text-4);
}

.version-pill {
  padding: 3px 11px;
  border-radius: 999px;
  background: #eaf7ff;
  border: 1px solid #d8eefb;
  color: var(--brand-dark);
  font-size: 11.5px;
  font-weight: 500;
  flex-shrink: 0;
}

.show-spacer {
  flex: 1;
}

.show-remain {
  font-size: 12.5px;
  color: var(--text-3);
  flex-shrink: 0;
}

.show-price {
  width: 74px;
  text-align: right;
  font-size: 19px;
  font-weight: 700;
  color: var(--gold-deep);
  flex-shrink: 0;
}

.show-btn {
  height: 36px;
  padding: 0 20px;
  border-radius: 999px;
  flex-shrink: 0;
  font-size: 13px;
}

.schedule-empty,
.schedule-loading {
  padding: 22px 0 8px;
  text-align: center;
  color: var(--text-4);
  font-size: 13px;
}

.schedule-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.seen-btn {
  height: 46px;
  padding: 0 20px;
  border-radius: 999px;
  border: 1px solid #cfe9f8;
  background: rgba(255, 255, 255, 0.82);
  color: var(--text-2);
  backdrop-filter: blur(8px);
  box-shadow: 0 6px 16px rgba(96, 153, 190, 0.1);
}

.seen-btn:hover,
.seen-btn:focus {
  border-color: #8fd6c2;
  color: #2f8e77;
  background: var(--mint-soft);
}

.seen-btn.is-seen {
  border-color: #8fd6c2;
  background: linear-gradient(135deg, #f1fcf9, #d9f5ec);
  color: #2f8e77;
  font-weight: 600;
}

.review-cta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 16px;
  padding: 16px 20px;
  border-radius: 18px;
  background: linear-gradient(135deg, #f8fdff 0%, #f1faff 100%);
  border: 1px solid #e2f2fb;
}

.review-cta.is-done {
  background: linear-gradient(135deg, #f3fcf9 0%, #ecf9f5 100%);
  border-color: #d4f0e5;
}

.review-cta .cta-text {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.review-cta .cta-text strong {
  font-size: 14.5px;
  color: var(--ink);
  font-weight: 700;
  letter-spacing: 0.3px;
}

.review-cta .cta-text span {
  font-size: 12.5px;
  color: var(--text-3);
  line-height: 1.6;
}

.review-cta .el-button {
  flex-shrink: 0;
  margin-left: 0;
}

.c-badge {
  display: inline-flex;
  align-items: center;
  padding: 1px 8px;
  border-radius: 999px;
  font-size: 11px;
  line-height: 18px;
  font-weight: 500;
}

.c-badge.is-buy {
  color: var(--brand-dark);
  background: var(--brand-soft);
  border: 1px solid #d3ecfb;
}

.c-badge.is-seen {
  color: #2f8e77;
  background: var(--mint-soft);
  border: 1px solid #c9efe4;
}

/* 评价 */
.comments-block {
  scroll-margin-top: 92px;
}

.review-form {
  margin-top: 16px;
  padding: 18px 20px;
  border-radius: 18px;
  background: linear-gradient(160deg, #f7fcff 0%, #f2fbff 100%);
  border: 1px solid #e2f2fb;
}

.review-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}

.review-label {
  font-size: 13px;
  color: var(--text-3);
}

.review-score-preview {
  font-size: 13px;
  font-weight: 700;
  color: var(--gold-deep);
  background: var(--gold-soft);
  padding: 1px 9px;
  border-radius: 999px;
}

.review-textarea :deep(.el-textarea__inner) {
  background: #ffffff;
  box-shadow: 0 0 0 1px #dfeff9 inset;
  border: none;
  padding: 12px 14px;
  font-size: 14px;
  border-radius: 14px;
}

.review-textarea :deep(.el-textarea__inner:focus) {
  box-shadow: 0 0 0 1.5px #8bcdf0 inset, 0 6px 16px rgba(102, 179, 221, 0.12) !important;
}

.review-actions {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.review-actions .el-button + .el-button {
  margin-left: 0;
}

.review-actions .el-button {
  border-radius: 999px;
  padding: 9px 24px;
}

.comment-list {
  margin-top: 8px;
}

.comment-item {
  display: flex;
  gap: 13px;
  padding: 17px 2px;
  border-bottom: 1px dashed #dceef9;
}

.comment-item:last-child {
  border-bottom: none;
  padding-bottom: 4px;
}

.c-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
  background: #e7f5fd;
  border: 2px solid #ffffff;
  box-shadow: 0 4px 12px rgba(96, 153, 190, 0.18);
}

.c-body {
  flex: 1;
  min-width: 0;
}

.c-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.c-name {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink);
}

.c-rate :deep(.el-rate__icon) {
  font-size: 13px;
  margin-right: 1px;
}

.c-score {
  font-size: 12.5px;
  font-weight: 700;
  color: var(--gold-deep);
}

.c-date {
  margin-left: auto;
  font-size: 12px;
  color: var(--text-4);
}

.c-content {
  margin: 7px 0 0;
  font-size: 14px;
  line-height: 1.8;
  color: var(--text-2);
  word-break: break-word;
}

.comment-empty {
  padding: 8px 0 4px;
}

.big-score.is-pending {
  font-size: 32px;
  letter-spacing: 3px;
  color: var(--brand-dark);
}

.pending-note {
  font-size: 12.5px;
  color: var(--text-3);
  letter-spacing: 0.5px;
}

@media (max-width: 720px) {
  .venue-bar { flex-direction: column; align-items: flex-start; gap: 8px; padding: 10px 12px; }
  .venue-bar-text span { white-space: normal; }
  .venue-change { align-self: flex-end; }

  .movie-detail { padding: 14px 0 8px; }
  .hero { border-radius: 22px; }
  .hero-inner { flex-direction: column; align-items: flex-start; gap: 18px; padding: 20px 18px 22px; }
  .hero-poster { width: 124px; height: 186px; border-radius: 14px; border-width: 3px; transform: rotate(-1deg); }
  .hero-title { font-size: 25px; letter-spacing: 1.4px; }
  .hero-original { font-size: 11.5px; }
  .big-score { font-size: 31px; }
  .hero-rate :deep(.el-rate__icon) { font-size: 15px; }
  .meta-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px 10px; padding: 11px 12px; margin-top: 14px; }
  .meta-item { font-size: 12px; }
  .meta-label { width: 28px; }
  .hero-actions { margin-top: 16px; width: 100%; }
  .buy-btn { flex: 1; height: 44px; padding: 0 12px; min-width: 130px; }
  .watch-btn { height: 44px; padding: 0 16px; }
  .detail-body { padding-top: 14px; }
  .block { padding: 18px 15px; border-radius: 20px; margin-bottom: 14px; }
  .desc { font-size: 13.5px; line-height: 1.85; }
  .date-tab { width: 72px; padding: 7px 0 6px; border-radius: 12px; }
  .show-card { flex-wrap: wrap; gap: 8px 12px; padding: 12px 13px; border-radius: 16px; }
  .show-time { width: auto; font-size: 20px; }
  .show-hall { width: auto; flex: 1; min-width: 80px; }
  .version-pill { order: 3; }
  .show-spacer { display: none; }
  .show-remain { order: 4; margin-left: auto; }
  .show-price { order: 5; width: auto; font-size: 17px; }
  .show-btn { order: 6; width: 100%; height: 36px; }
  .review-form { padding: 14px 13px; border-radius: 16px; }
  .review-cta { flex-direction: column; align-items: flex-start; padding: 14px 13px; border-radius: 16px; }
  .review-cta .el-button { width: 100%; }
  .comment-item { gap: 10px; padding: 14px 0; }
  .c-avatar { width: 34px; height: 34px; }
  .c-date { margin-left: 0; width: 100%; }
}

.detail-state {
  padding: 56px 0 80px;
}
</style>
