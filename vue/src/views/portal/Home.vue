<template>
  <div class="home container">
    <!-- 顶部轮播 Hero -->
    <section v-if="banners.length" class="hero" @mouseenter="stopAuto" @mouseleave="startAuto">
      <transition name="hero-fade" mode="out-in">
        <div :key="current.id" class="hero-slide">
          <div class="hero-bg" :style="{ backgroundImage: `url(${fileUrl(current.poster)})` }"></div>
          <div class="hero-mask"></div>
          <div class="hero-content">
            <div class="hero-info">
              <p class="hero-eyebrow">GUANGYU CINEMA · 今日展映</p>
              <h1 class="hero-title">光落成屿，好戏开场</h1>
              <p class="hero-sub">在线选座 · 想看片单 · 散场影评</p>
              <div class="hero-search">
                <el-icon class="hero-search-icon"><Search /></el-icon>
                <input v-model="keyword" type="text" placeholder="搜片名、导演或演员..." @keyup.enter="goSearch" />
                <button type="button" @click="goSearch">
                  <el-icon><Search /></el-icon>
                  <span>搜索</span>
                </button>
              </div>
            </div>
            <div class="hero-poster" @click="goDetail(current.id)">
              <img :src="fileUrl(current.poster)" :alt="current.title" />
              <div class="hero-poster-mask"></div>
              <div class="hero-poster-meta">
                <span class="hero-poster-score">{{ Number(current.score || 0).toFixed(1) }}分</span>
                <span class="hero-poster-genre">{{ genreOf(current.category) }}</span>
              </div>
            </div>
          </div>
        </div>
      </transition>
      <div class="hero-dots">
        <button
          v-for="(b, i) in banners"
          :key="b.id"
          type="button"
          class="hero-dot"
          :class="{ active: i === currentIndex }"
          :aria-label="`切换到第 ${i + 1} 张推荐影片`"
          @click="currentIndex = i"
        ></button>
      </div>
    </section>

    <!-- 分类快捷入口 -->
    <section class="cats">
      <button v-for="c in categories" :key="c.id" type="button" class="cat-pill" @click="goCategory(c.name)">
        {{ c.name }}
      </button>
    </section>

    <div class="home-body">
      <div class="home-main">
        <!-- 正在热映 -->
        <section class="section">
          <div class="section-head">
            <h2 class="bar-title">正在热映</h2>
            <router-link to="/movies" class="more-link">查看全部 <el-icon><ArrowRight /></el-icon></router-link>
          </div>
          <div class="movie-grid">
            <MovieCard v-for="m in hotMovies" :key="m.id" :movie="m" />
          </div>
        </section>

        <!-- 即将上映 -->
        <section class="section">
          <div class="section-head">
            <h2 class="bar-title">即将开场</h2>
            <router-link :to="{ path: '/movies', query: { status: 0 } }" class="more-link">查看全部 <el-icon><ArrowRight /></el-icon></router-link>
          </div>
          <div class="movie-grid">
            <MovieCard v-for="m in comingMovies" :key="m.id" :movie="m" />
          </div>
          <el-empty v-if="!comingMovies.length" description="暂无即将上映的影片" :image-size="80" />
        </section>
      </div>

      <!-- 好评榜 -->
      <aside class="ranking-card">
        <div class="ranking-head">
          <h3 class="ranking-title">口碑榜</h3>
          <router-link to="/boards?type=rating" class="more-link">完整榜单 <el-icon><ArrowRight /></el-icon></router-link>
        </div>
        <p class="ranking-sub">按评分精选口碑佳作</p>
        <ul class="ranking-list">
          <li v-for="(m, i) in rankings" :key="m.id" class="ranking-item" @click="goDetail(m.id)">
            <span class="rank-no" :class="{ top: i < 3 }">{{ i + 1 }}</span>
            <img class="rank-poster" :src="fileUrl(m.poster)" :alt="m.title" />
            <div class="rank-info">
              <div class="rank-name">{{ m.title }}</div>
              <div class="rank-genre">{{ genreOf(m.category) }}</div>
            </div>
            <span class="rank-score">{{ Number(m.score).toFixed(1) }}</span>
          </li>
        </ul>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Search } from '@element-plus/icons-vue'
import MovieCard from '../../components/common/MovieCard.vue'
import { getHome } from '../../api/portal'
import { fileUrl } from '../../utils/fileUrl'

const router = useRouter()
const keyword = ref('')
const banners = ref([])
const hotMovies = ref([])
const comingMovies = ref([])
const categories = ref([])
const rankings = ref([])
const currentIndex = ref(0)
let timer = null

const current = computed(() => banners.value[currentIndex.value] || {})

function genreOf(category) {
  return (category || '').split(',').filter(Boolean).join(' / ')
}

function goSearch() {
  router.push({ path: '/movies', query: keyword.value.trim() ? { keyword: keyword.value.trim() } : {} })
}

function goCategory(name) {
  router.push({ path: '/movies', query: { category: name } })
}

function goDetail(id) {
  router.push(`/movies/${id}`)
}

function startAuto() {
  stopAuto()
  if (banners.value.length > 1) {
    timer = setInterval(() => {
      currentIndex.value = (currentIndex.value + 1) % banners.value.length
    }, 5000)
  }
}

function stopAuto() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

async function load() {
  try {
    const res = await getHome()
    const d = res.data || {}
    banners.value = d.banners || []
    hotMovies.value = d.hotMovies || []
    comingMovies.value = d.comingMovies || []
    categories.value = d.categories || []
    rankings.value = d.rankings || []
    if (!destroyed) startAuto()
  } catch (e) {
    // 拦截器已提示
  }
}

let destroyed = false
onMounted(load)
onBeforeUnmount(() => {
  destroyed = true
  stopAuto()
})
</script>

<style scoped>
.home {
  position: relative;
  padding-top: 28px;
}

/* Hero：晨光海面 + 珍珠白玻璃 */
.hero {
  position: relative;
  height: 402px;
  border-radius: 28px;
  overflow: hidden;
  background: linear-gradient(128deg, #dff4ff 0%, #eefaff 42%, #fff8ec 100%);
  border: 1px solid rgba(255, 255, 255, 0.92);
  box-shadow: 0 24px 60px rgba(96, 153, 190, 0.2), inset 0 1px 0 rgba(255, 255, 255, 0.9);
}

.hero::before {
  content: '';
  position: absolute;
  right: -90px;
  top: -130px;
  width: 420px;
  height: 420px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 228, 178, 0.68) 0%, rgba(255, 244, 222, 0.25) 52%, transparent 72%);
  pointer-events: none;
  z-index: 1;
}

.hero::after {
  content: '';
  position: absolute;
  left: -80px;
  bottom: -190px;
  width: 520px;
  height: 300px;
  border-radius: 50%;
  background: radial-gradient(ellipse, rgba(156, 216, 247, 0.45) 0%, transparent 68%);
  pointer-events: none;
  z-index: 1;
}

.hero-slide {
  position: absolute;
  inset: 0;
}

.hero-bg {
  position: absolute;
  inset: -60px;
  background-size: cover;
  background-position: center 28%;
  filter: blur(58px) saturate(1.12) brightness(1.16);
  opacity: 0.42;
  transform: scale(1.2);
}

.hero-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(102deg, rgba(246, 252, 255, 0.96) 0%, rgba(240, 250, 255, 0.88) 40%, rgba(253, 251, 245, 0.55) 74%, rgba(255, 246, 232, 0.3) 100%);
}

.hero-content {
  position: relative;
  z-index: 3;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 58px 0 54px;
}

.hero-info {
  max-width: 630px;
}

.hero-eyebrow {
  margin: 0 0 12px;
  font-size: 11.5px;
  font-weight: 600;
  letter-spacing: 3px;
  color: var(--brand-dark);
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 5px 13px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(202, 232, 249, 0.9);
  box-shadow: 0 4px 12px rgba(102, 179, 221, 0.1);
}

.hero-title {
  margin: 0;
  font-family: var(--font-serif);
  font-size: 43px;
  line-height: 1.28;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 3px;
  text-shadow: 0 2px 14px rgba(255, 255, 255, 0.8);
}

.hero-sub {
  margin: 14px 0 28px;
  font-size: 14.5px;
  color: var(--text-2);
  letter-spacing: 2.2px;
}

.hero-search {
  position: relative;
  display: flex;
  align-items: center;
  width: 446px;
  max-width: 100%;
  height: 52px;
  padding: 5px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid rgba(214, 237, 251, 0.95);
  box-shadow: 0 14px 34px rgba(96, 153, 190, 0.16), inset 0 1px 0 #fff;
}

.hero-search-icon {
  position: absolute;
  left: 20px;
  top: 50%;
  transform: translateY(-50%);
  font-size: 16px;
  color: var(--sky-500);
  pointer-events: none;
}

.hero-search input {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: none;
  outline: none;
  padding: 0 10px 0 44px;
  font-size: 14px;
  color: var(--ink);
  background: transparent;
}

.hero-search input::placeholder {
  color: var(--text-4);
  letter-spacing: 0.3px;
}

.hero-search button {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  height: 42px;
  padding: 0 24px;
  border: none;
  outline: none;
  border-radius: 999px;
  background: linear-gradient(135deg, #86cdf0 0%, #66b3dd 55%, #5aa8d6 100%);
  color: #fff;
  font-size: 13.5px;
  font-weight: 600;
  letter-spacing: 0.5px;
  cursor: pointer;
  box-shadow: 0 8px 18px rgba(102, 179, 221, 0.32);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.hero-search button:hover {
  transform: translateY(-1px);
  box-shadow: 0 10px 22px rgba(102, 179, 221, 0.42);
}

.hero-search button .el-icon {
  font-size: 14px;
}

.hero-poster {
  position: relative;
  width: 196px;
  height: 318px;
  border-radius: 20px;
  overflow: hidden;
  border: 4px solid rgba(255, 255, 255, 0.92);
  box-shadow: 0 24px 50px rgba(74, 133, 172, 0.3), 0 0 0 1px rgba(190, 225, 246, 0.6);
  margin-right: 14px;
  cursor: pointer;
  flex-shrink: 0;
  transform: rotate(2deg);
  transition: transform 0.35s ease, box-shadow 0.35s ease;
  background: #dff1fc;
}

.hero-poster:hover {
  transform: rotate(0deg) translateY(-4px) scale(1.02);
  box-shadow: 0 30px 56px rgba(74, 133, 172, 0.36), 0 0 0 1px rgba(190, 225, 246, 0.8);
}

.hero-poster img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.hero-poster-mask {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  height: 108px;
  background: linear-gradient(180deg, rgba(20, 50, 74, 0) 0%, rgba(20, 50, 74, 0.74) 100%);
  pointer-events: none;
}

.hero-poster-meta {
  position: absolute;
  left: 12px;
  right: 12px;
  bottom: 13px;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  pointer-events: none;
}

.hero-poster-score {
  display: inline-block;
  padding: 2px 10px;
  font-size: 13px;
  font-weight: 800;
  line-height: 20px;
  color: #7a4a12;
  background: linear-gradient(135deg, #fff3d8, #ffdda1);
  border-radius: 999px;
  box-shadow: 0 3px 8px rgba(120, 80, 20, 0.18);
}

.hero-poster-genre {
  max-width: 100%;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.92);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  text-shadow: 0 1px 4px rgba(10, 35, 55, 0.5);
}

.hero-dots {
  position: absolute;
  bottom: 20px;
  left: 54px;
  display: flex;
  gap: 7px;
  z-index: 4;
}

.hero-dot {
  width: 8px;
  height: 8px;
  padding: 0;
  border: none;
  border-radius: 999px;
  background: rgba(95, 157, 194, 0.25);
  cursor: pointer;
  transition: all 0.28s ease;
}

.hero-dot.active {
  width: 26px;
  background: linear-gradient(90deg, #86cdf0, #5faedb);
  box-shadow: 0 3px 8px rgba(102, 179, 221, 0.36);
}

.hero-fade-enter-active,
.hero-fade-leave-active {
  transition: opacity 0.45s ease;
}
.hero-fade-enter-from,
.hero-fade-leave-to {
  opacity: 0;
}

/* 分类胶囊 */
.cats {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin: 20px 0 4px;
}

.cat-pill {
  height: 36px;
  padding: 0 19px;
  border-radius: 999px;
  border: 1px solid rgba(217, 237, 249, 0.95);
  background: rgba(255, 255, 255, 0.82);
  color: var(--text-2);
  font-size: 13px;
  cursor: pointer;
  backdrop-filter: blur(6px);
  box-shadow: 0 4px 12px rgba(102, 160, 196, 0.06);
  transition: all 0.2s ease;
}

.cat-pill:hover {
  color: var(--brand-dark);
  border-color: #a8dbf3;
  background: linear-gradient(135deg, #ffffff, #e7f6fe);
  box-shadow: 0 6px 16px rgba(102, 179, 221, 0.16);
  transform: translateY(-1px);
}

/* 主体两栏 */
.home-body {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 286px;
  gap: 28px;
  align-items: start;
  margin-top: 26px;
}

.section {
  margin-bottom: 34px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.more-link {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  height: 30px;
  padding: 0 13px;
  border-radius: 999px;
  font-size: 12.5px;
  color: var(--text-3);
  background: rgba(255, 255, 255, 0.62);
  border: 1px solid rgba(222, 240, 251, 0.9);
  transition: all 0.2s ease;
}

.more-link:hover {
  color: var(--brand-dark);
  background: #fff;
  border-color: #b4dff4;
  box-shadow: 0 4px 12px rgba(102, 179, 221, 0.12);
}

.more-link .el-icon {
  font-size: 11px;
}

.movie-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 22px 18px;
}

/* 口碑榜 */
.ranking-card {
  position: sticky;
  top: 96px;
  padding: 22px 18px 14px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 16px 38px rgba(96, 153, 190, 0.13), inset 0 1px 0 #fff;
  backdrop-filter: blur(12px);
}

.ranking-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.ranking-title {
  margin: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  font-family: var(--font-serif);
  font-size: 18.5px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 1px;
}

.ranking-title::before {
  content: '';
  width: 5px;
  height: 18px;
  border-radius: 999px;
  background: linear-gradient(180deg, #ffe0a6, #f2bd6a);
  box-shadow: 0 2px 8px rgba(242, 189, 106, 0.4);
}

.ranking-sub {
  margin: 7px 0 12px;
  font-size: 12px;
  color: var(--text-4);
  letter-spacing: 0.4px;
}

.ranking-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 6px;
  margin: 0 -6px;
  border-radius: 12px;
  cursor: pointer;
  border-bottom: 1px solid #f0f8fd;
  transition: background 0.2s ease;
}

.ranking-item:last-child {
  border-bottom: none;
}

.ranking-item:hover {
  background: rgba(234, 247, 255, 0.8);
}

.rank-no {
  width: 20px;
  height: 20px;
  border-radius: 7px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: #91aabc;
  background: #f0f8fd;
  flex-shrink: 0;
}

.rank-no.top {
  color: #9a651f;
  background: linear-gradient(135deg, #fff2d8, #ffdda1);
  box-shadow: 0 3px 8px rgba(242, 189, 106, 0.25);
}

.rank-poster {
  width: 38px;
  height: 54px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
  background: #e7f4fc;
  box-shadow: 0 4px 10px rgba(80, 130, 165, 0.16);
}

.rank-info {
  flex: 1;
  min-width: 0;
}

.rank-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.2s;
}

.ranking-item:hover .rank-name {
  color: var(--brand-dark);
}

.rank-genre {
  margin-top: 2px;
  font-size: 11px;
  color: var(--text-4);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rank-score {
  font-size: 13px;
  font-weight: 700;
  color: var(--gold-deep);
  flex-shrink: 0;
}

@media (max-width: 720px) {
  .home { padding-top: 14px; }
  .hero { height: 316px; border-radius: 22px; }
  .hero-content { padding: 22px 16px 34px; align-items: flex-start; }
  .hero-info { max-width: 100%; }
  .hero-eyebrow { font-size: 9px; letter-spacing: 1.4px; padding: 4px 8px; margin-bottom: 9px; max-width: calc(100% - 84px); overflow: hidden; white-space: nowrap; }
  .hero-title { font-size: 22px; max-width: calc(100% - 86px); line-height: 1.35; letter-spacing: 1px; }
  .hero-sub { margin: 8px 0 16px; font-size: 11.5px; max-width: calc(100% - 82px); letter-spacing: 0.6px; }
  .hero-search { width: 100%; height: 44px; padding: 4px; }
  .hero-search-icon { left: 15px; font-size: 14px; }
  .hero-search input { font-size: 12.5px; padding-left: 34px; }
  .hero-search button { height: 36px; padding: 0 15px; font-size: 12.5px; gap: 3px; }
  .hero-poster { position: absolute; right: 12px; top: 12px; width: 70px; height: 110px; margin: 0; border-width: 3px; border-radius: 13px; transform: rotate(3deg); }
  .hero-poster-meta { left: 6px; right: 6px; bottom: 6px; gap: 3px; }
  .hero-poster-mask { height: 58px; }
  .hero-poster-score { font-size: 9px; line-height: 15px; padding: 1px 6px; }
  .hero-poster-genre { font-size: 8.5px; }
  .hero-dots { left: 20px; bottom: 14px; }
  .cats { gap: 8px; margin: 14px 0 2px; }
  .cat-pill { height: 31px; padding: 0 13px; font-size: 12px; }
  .home-body { grid-template-columns: minmax(0, 1fr); gap: 20px; margin-top: 18px; }
  .movie-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px 12px; }
  .ranking-card { position: static; padding: 18px 14px 10px; border-radius: 20px; }
  .section { margin-bottom: 22px; }
  .section-head { margin-bottom: 12px; }
}
</style>
