<template>
  <div class="cinema-page container">
    <!-- 地区与门店地址选择 -->
    <section class="region-panel">
      <div class="region-head">
        <div class="region-title">
          <p class="eyebrow">REGION &amp; ADDRESS · 地区与门店</p>
          <h1 class="region-h1">选择地区与影院地址</h1>
          <p class="region-sub">先选城市，再按行政区、商圈筛选门店，点选地址即可查看该店的影厅与排片</p>
        </div>
        <button type="button" class="city-btn" @click="cityPickerOpen = true">
          <el-icon class="city-btn-pin"><Location /></el-icon>
          <span class="city-btn-text">
            <strong>{{ region.cityName }}</strong>
            <em>切换城市</em>
          </span>
          <el-icon class="city-btn-arrow"><ArrowDown /></el-icon>
        </button>
      </div>

      <div class="filter-row">
        <div class="filter-item">
          <span class="filter-label">行政区</span>
          <el-select
            v-model="district"
            placeholder="全部区域"
            class="filter-select"
            @change="onDistrictChange"
          >
            <el-option label="全部区域" value="" />
            <el-option v-for="d in region.districts" :key="d.name" :label="d.name" :value="d.name" />
          </el-select>
        </div>
        <div class="filter-item">
          <span class="filter-label">商圈</span>
          <el-select v-model="area" placeholder="全部商圈" class="filter-select" @change="loadVenues">
            <el-option label="全部商圈" value="" />
            <el-option v-for="a in areaOptions" :key="a" :label="a" :value="a" />
          </el-select>
        </div>
        <div class="filter-summary">
          {{ region.cityName }}共 <strong>{{ venues.length }}</strong> 家门店
          <template v-if="region.venue"> · 当前：{{ region.venue.name }}</template>
        </div>
      </div>

      <div v-if="venues.length" class="venue-grid">
        <button
          v-for="v in venues"
          :key="v.id"
          type="button"
          class="venue-card"
          :class="{ active: v.id === region.venueId }"
          @click="chooseVenue(v)"
        >
          <div class="venue-top">
            <span class="venue-name">{{ v.name }}</span>
            <span v-if="v.id === region.venueId" class="venue-now">当前门店</span>
          </div>
          <div class="venue-area">
            <el-icon><LocationFilled /></el-icon>
            <span>{{ v.district }} · {{ v.businessArea }}</span>
          </div>
          <div class="venue-addr">{{ v.address }}</div>
          <div class="venue-sub">{{ v.subway }}</div>
          <div class="venue-meta">
            <span class="vm-chip" :class="{ off: !v.todayShows }">今日 {{ v.todayShows }} 场</span>
            <span v-if="v.minPrice !== null && v.minPrice !== undefined" class="vm-price">¥{{ formatMoney(v.minPrice) }} 起</span>
            <span v-else class="vm-off">今日暂无场次</span>
          </div>
        </button>
      </div>
      <div v-else-if="loadingVenues" class="venues-state">
        <el-icon class="is-loading"><Loading /></el-icon> 正在查询门店...
      </div>
      <div v-else class="venues-state">
        <el-empty description="该地区暂无门店，换个区域看看" :image-size="66" />
      </div>
    </section>

    <!-- 已选门店：地址与概览 -->
    <template v-if="region.venue">
      <section class="cinema-hero">
        <div class="hero-main">
          <p class="eyebrow">GUANGYU CINEMA · {{ region.venue.cityName }}{{ region.venue.district }}</p>
          <h1 class="cinema-title">光屿电影 <span>{{ region.venue.name }}</span></h1>
          <p class="cinema-addr">
            <el-icon><Location /></el-icon>
            <span>{{ region.venue.address }}</span>
          </p>
          <p class="cinema-subway">{{ region.venue.subway }} · 联系电话 {{ region.venue.phone }}</p>
          <div class="cinema-tags">
            <span v-for="t in region.venue.tags" :key="t">{{ t }}</span>
          </div>
          <div class="addr-actions">
            <button type="button" class="addr-btn" @click="copyAddress">
              <el-icon><CopyDocument /></el-icon>复制门店地址
            </button>
            <router-link to="/movies" class="addr-btn ghost">看看今日热映</router-link>
          </div>
        </div>
        <div class="hero-stats">
          <div class="hero-stat">
            <strong>{{ halls.length }}</strong>
            <span>个影厅</span>
          </div>
          <div class="hero-stat">
            <strong>{{ todayShows }}</strong>
            <span>今日可售场次</span>
          </div>
          <div class="hero-stat">
            <strong>{{ region.venue.openHours }}</strong>
            <span>营业时间</span>
          </div>
        </div>
      </section>

      <section class="hall-row">
        <div v-for="h in halls" :key="h.id" class="hall-card">
          <span class="hall-badge">{{ h.type === 'IMAX' ? 'IMAX' : h.type === '4DX' ? '4DX' : h.type }}</span>
          <div class="hall-info">
            <strong>{{ h.name }}</strong>
            <span>{{ h.type }} · {{ h.totalSeats }} 座 · {{ h.rowCount }}×{{ h.colCount }} 排布</span>
          </div>
        </div>
      </section>

      <section class="sched-panel">
        <div class="sched-head">
          <div>
            <h2 class="bar-title">{{ region.venue.name }} · 影院排片</h2>
            <p class="sched-sub">选择日期与影片查看场次与余座；切换上方门店即可查看对应地址的排片</p>
          </div>
          <el-select v-model="movieId" clearable placeholder="全部影片" class="movie-select" @change="loadSchedules">
            <el-option v-for="m in movies" :key="m.id" :label="m.title" :value="m.id" />
          </el-select>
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

        <div v-if="schedules.length" class="sched-list">
          <div v-for="s in schedules" :key="s.id" class="sched-row" :class="{ 'is-ended': s.status !== 1 }">
            <img class="s-poster" :src="fileUrl(s.moviePoster)" :alt="s.movieTitle" @error="onPosterError" @click="goMovie(s.movieId)" />
            <div class="s-main">
              <div class="s-title" @click="goMovie(s.movieId)">{{ s.movieTitle }}</div>
              <div class="s-meta">
                <span class="chip">{{ s.hallName }} · {{ s.hallType }}</span>
                <span v-if="s.version" class="chip">{{ s.version }}</span>
                <span>{{ s.duration }} 分钟</span>
              </div>
            </div>
            <div class="s-time">
              <strong>{{ fmtTime(s.startTime) }}</strong>
              <span>{{ fmtTime(s.endTime) }} 散场</span>
            </div>
            <div class="s-price">¥{{ formatMoney(s.price) }}</div>
            <div class="s-remain">{{ s.status !== 1 ? '已开场' : (s.remainSeats <= 0 ? '已售罄' : '余 ' + s.remainSeats + ' 座') }}</div>
            <el-button v-if="s.status === 1 && s.remainSeats > 0" type="primary" round size="small" class="s-btn" @click="buy(s)">选座购票</el-button>
            <el-button v-else round size="small" class="s-btn" disabled>{{ s.status !== 1 ? '不可购票' : '已售罄' }}</el-button>
          </div>
        </div>
        <div v-else-if="!loadingSchedules" class="sched-empty">
          <el-empty description="该日期暂无排片，换个日期或门店看看" :image-size="100" />
        </div>
        <div v-else class="sched-loading">
          <el-icon class="is-loading"><Loading /></el-icon> 正在查询场次...
        </div>
      </section>
    </template>

    <div v-else-if="!loadingVenues" class="cinema-empty">
      <el-empty description="请选择城市与门店查看排片" :image-size="96" />
    </div>

    <CityPickerDialog v-model="cityPickerOpen" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading, Location, LocationFilled, ArrowDown, CopyDocument } from '@element-plus/icons-vue'
import { getMovies, getCinemaHalls, getCinemaSchedules, getCinemaVenues } from '../../api/portal'
import { useUserStore } from '../../stores/useUserStore'
import { useRegionStore } from '../../stores/useRegionStore'
import { fileUrl, DEFAULT_AVATAR } from '../../utils/fileUrl'
import { buildDateTabs, formatMoney } from '../../utils/format'
import CityPickerDialog from '../../components/common/CityPickerDialog.vue'

const router = useRouter()
const store = useUserStore()
const region = useRegionStore()

const cityPickerOpen = ref(false)
const dateTabs = ref(buildDateTabs(7))
const activeDate = ref(dateTabs.value[0].value)
const halls = ref([])
const movies = ref([])
const movieId = ref(null)
const schedules = ref([])
const loadingSchedules = ref(false)
const todayShows = ref(0)
const venues = ref([])
const loadingVenues = ref(false)
const district = ref('')
const area = ref('')
let scheduleSeq = 0

const areaOptions = computed(() => {
  const districts = region.districts || []
  if (district.value) {
    const hit = districts.find((d) => d.name === district.value)
    return hit ? hit.areas || [] : []
  }
  const all = []
  for (const d of districts) for (const a of d.areas || []) if (!all.includes(a)) all.push(a)
  return all
})

function fmtTime(value) {
  return String(value || '').replace('T', ' ').slice(11, 16)
}

function onPosterError(e) {
  e.target.src = DEFAULT_AVATAR
}

function goMovie(id) {
  router.push(`/movies/${id}`)
}

function buy(s) {
  if (!store.isLogin) {
    ElMessage.warning('请先登录后再选座购票')
    router.push({ path: '/login', query: { redirect: `/seats/${s.id}` } })
    return
  }
  router.push(`/seats/${s.id}`)
}

async function copyAddress() {
  const v = region.venue
  if (!v) return
  const text = `${v.cityName}${v.district}${v.address}`
  try {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      await navigator.clipboard.writeText(text)
    } else {
      const el = document.createElement('textarea')
      el.value = text
      el.style.position = 'fixed'
      el.style.opacity = '0'
      document.body.appendChild(el)
      el.select()
      document.execCommand('copy')
      document.body.removeChild(el)
    }
    ElMessage.success('门店地址已复制')
  } catch (e) {
    ElMessage.info(text)
  }
}

async function loadVenues() {
  loadingVenues.value = true
  try {
    const params = { cityCode: region.cityCode }
    if (district.value) params.district = district.value
    if (area.value) params.area = area.value
    const res = await getCinemaVenues(params)
    venues.value = res.data || []
  } catch (e) {
    venues.value = []
  } finally {
    loadingVenues.value = false
  }
}

function onDistrictChange() {
  area.value = ''
  loadVenues()
}

function chooseVenue(v) {
  if (!v || v.id === region.venueId) return
  region.selectVenue(v)
}

async function loadSchedules() {
  const vid = region.venue?.id
  if (!vid) {
    schedules.value = []
    return
  }
  const seq = ++scheduleSeq
  loadingSchedules.value = true
  try {
    const params = { date: activeDate.value, venueId: vid }
    if (movieId.value) params.movieId = movieId.value
    const res = await getCinemaSchedules(params)
    if (seq !== scheduleSeq) return
    schedules.value = res.data || []
  } catch (e) {
    if (seq === scheduleSeq) schedules.value = []
  } finally {
    if (seq === scheduleSeq) loadingSchedules.value = false
  }
}

async function refreshToday() {
  const vid = region.venue?.id
  if (!vid) {
    todayShows.value = 0
    return
  }
  try {
    const res = await getCinemaSchedules({ date: dateTabs.value[0].value, venueId: vid })
    if (vid === region.venue?.id) {
      todayShows.value = (res.data || []).filter((x) => x.status === 1).length
    }
  } catch (e) {
    todayShows.value = 0
  }
}

async function loadHalls() {
  const vid = region.venue?.id
  if (!vid) {
    halls.value = []
    return
  }
  try {
    const res = await getCinemaHalls(vid)
    if (vid === region.venue?.id) halls.value = res.data || []
  } catch (e) {
    halls.value = []
  }
}

let loadedVenueId = null
async function loadVenueData(force = false) {
  const vid = region.venue?.id
  if (!vid) return
  // 同一门店已加载过则不重复请求（切换门店时会传 force 或 venueId 变化）
  if (!force && loadedVenueId === vid) return
  loadedVenueId = vid
  await Promise.all([loadHalls(), loadSchedules(), refreshToday()])
}

/** 跨天后刷新 7 天日期 Tab */
function refreshDateTabs() {
  const tabs = buildDateTabs(7)
  const current = activeDate.value
  dateTabs.value = tabs
  if (!tabs.some((t) => t.value === current)) {
    activeDate.value = tabs[0].value
    loadSchedules()
  }
}

function onVisibilityChange() {
  if (document.visibilityState === 'visible') {
    refreshDateTabs()
    loadVenueData(true)
  }
}

function selectDate(val) {
  if (activeDate.value === val) return
  activeDate.value = val
  loadSchedules()
}

watch(
  () => region.cityCode,
  () => {
    district.value = ''
    area.value = ''
    loadVenues()
  }
)

let venueReady = false
watch(
  () => region.venueId,
  (id, old) => {
    if (!id) return
    if (!venueReady) return
    if (id !== old) loadVenueData(true)
  }
)

onMounted(async () => {
  try {
    const moviesRes = await getMovies({ page: 1, size: 50 })
    movies.value = moviesRes.data?.records || []
  } catch (e) {
    // 拦截器已提示
  }
  await region.init()
  venueReady = true
  refreshDateTabs()
  await loadVenues()
  await loadVenueData()
  document.addEventListener('visibilitychange', onVisibilityChange)
})

onBeforeUnmount(() => {
  document.removeEventListener('visibilitychange', onVisibilityChange)
})
</script>

<style scoped>
.cinema-page {
  padding: 26px 0 48px;
}

/* ---------- 地区与门店选择 ---------- */
.region-panel {
  padding: 24px 26px 22px;
  border-radius: 26px;
  background:
    radial-gradient(360px 200px at 96% 0%, rgba(255, 233, 190, 0.72), transparent 70%),
    linear-gradient(135deg, rgba(255, 255, 255, 0.94) 0%, rgba(245, 252, 255, 0.92) 100%);
  border: 1px solid rgba(255, 255, 255, 0.96);
  box-shadow: 0 16px 42px rgba(90, 150, 188, 0.13);
}

.region-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
}

.eyebrow {
  margin: 0 0 7px;
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 2.8px;
  color: var(--brand-dark);
}

.region-h1 {
  margin: 0;
  font-family: var(--font-serif);
  font-size: 25px;
  letter-spacing: 1.6px;
  color: var(--ink);
}

.region-sub {
  margin: 8px 0 0;
  font-size: 12.5px;
  color: var(--text-3);
}

.city-btn {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  padding: 9px 14px 9px 12px;
  border-radius: 16px;
  border: 1px solid rgba(190, 226, 244, 0.95);
  background: rgba(255, 255, 255, 0.92);
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 6px 16px rgba(102, 179, 221, 0.1);
}

.city-btn:hover {
  border-color: #9fd5f2;
  transform: translateY(-1px);
  box-shadow: 0 10px 22px rgba(102, 179, 221, 0.18);
}

.city-btn-pin {
  font-size: 16px;
  color: var(--brand);
}

.city-btn-text {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 1px;
  line-height: 1.15;
}

.city-btn-text strong {
  font-size: 15px;
  color: var(--ink);
  letter-spacing: 0.5px;
}

.city-btn-text em {
  font-style: normal;
  font-size: 10.5px;
  color: var(--text-4);
}

.city-btn-arrow {
  font-size: 12px;
  color: var(--text-4);
}

.filter-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 18px;
  padding-top: 16px;
  border-top: 1px dashed #dbeefb;
}

.filter-item {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.filter-label {
  font-size: 12px;
  color: var(--text-3);
  white-space: nowrap;
}

.filter-select {
  width: 148px;
}

.filter-summary {
  margin-left: auto;
  font-size: 12px;
  color: var(--text-4);
}

.filter-summary strong {
  color: var(--brand-dark);
  font-size: 13px;
}

.venue-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-top: 16px;
}

.venue-card {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 5px;
  padding: 14px 16px 13px;
  border-radius: 18px;
  border: 1px solid #e3f1fb;
  background: rgba(255, 255, 255, 0.86);
  text-align: left;
  cursor: pointer;
  transition: all 0.2s ease;
  font-family: inherit;
}

.venue-card:hover {
  border-color: #b3dff4;
  background: #fff;
  transform: translateY(-2px);
  box-shadow: 0 12px 26px rgba(96, 153, 190, 0.14);
}

.venue-card.active {
  border-color: transparent;
  background: linear-gradient(150deg, #ffffff 0%, #eaf8ff 100%);
  box-shadow: 0 0 0 2px rgba(102, 179, 221, 0.55) inset, 0 12px 26px rgba(102, 179, 221, 0.18);
}

.venue-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.venue-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 0.3px;
}

.venue-now {
  flex-shrink: 0;
  padding: 2px 9px;
  border-radius: 999px;
  font-size: 10px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #82c9ec, #5faedb);
  box-shadow: 0 4px 10px rgba(102, 179, 221, 0.28);
}

.venue-area {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11.5px;
  color: var(--brand-dark);
}

.venue-addr {
  font-size: 12.5px;
  color: var(--text-1);
  line-height: 1.5;
}

.venue-sub {
  font-size: 11px;
  color: var(--text-4);
  line-height: 1.5;
}

.venue-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 4px;
}

.vm-chip {
  padding: 2px 9px;
  border-radius: 999px;
  font-size: 10.5px;
  color: var(--brand-dark);
  background: #eaf7ff;
  border: 1px solid #d9eefb;
}

.vm-chip.off {
  color: var(--text-4);
  background: #f4f7fa;
  border-color: #e6edf3;
}

.vm-price {
  font-size: 12.5px;
  font-weight: 700;
  color: var(--gold-deep);
}

.vm-off {
  font-size: 11px;
  color: var(--text-4);
}

.venues-state {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 22px 0 8px;
  color: var(--text-4);
  font-size: 12.5px;
}

/* ---------- 门店主视觉 ---------- */
.cinema-hero {
  position: relative;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 22px;
  margin-top: 18px;
  padding: 28px 32px;
  border-radius: 28px;
  overflow: hidden;
  background:
    radial-gradient(340px 220px at 88% 8%, rgba(255, 232, 188, 0.92), transparent 70%),
    radial-gradient(420px 280px at 4% 100%, rgba(157, 216, 247, 0.72), transparent 72%),
    linear-gradient(135deg, #e2f5ff 0%, #f1fbff 48%, #fff7ea 100%);
  border: 1px solid rgba(255, 255, 255, 0.96);
  box-shadow: 0 20px 52px rgba(90, 150, 188, 0.17);
}

.cinema-hero::after {
  content: '';
  position: absolute;
  right: 90px;
  top: -66px;
  width: 150px;
  height: 150px;
  border-radius: 50%;
  background: radial-gradient(circle at 40% 35%, #fffdf6, #ffe8b8 58%, #ffd690 100%);
  opacity: 0.55;
  pointer-events: none;
}

.hero-main {
  position: relative;
  z-index: 1;
}

.cinema-title {
  margin: 0;
  font-family: var(--font-serif);
  font-size: 30px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 2.2px;
}

.cinema-title span {
  font-size: 17px;
  font-weight: 500;
  color: var(--text-2);
  letter-spacing: 1px;
  margin-left: 8px;
}

.cinema-addr {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 12px 0 4px;
  font-size: 13.5px;
  color: var(--text-1);
}

.cinema-addr .el-icon {
  color: var(--brand);
}

.cinema-subway {
  margin: 0 0 12px;
  font-size: 12px;
  color: var(--text-3);
}

.cinema-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.cinema-tags span {
  padding: 4px 12px;
  border-radius: 999px;
  font-size: 11.5px;
  color: var(--text-2);
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 4px 12px rgba(96, 153, 190, 0.08);
}

.addr-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 9px;
  margin-top: 14px;
}

.addr-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 32px;
  padding: 0 14px;
  border-radius: 999px;
  border: 1px solid rgba(160, 214, 244, 0.8);
  background: rgba(255, 255, 255, 0.86);
  color: var(--brand-dark);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
  font-family: inherit;
}

.addr-btn:hover {
  background: #fff;
  border-color: #8bcdf0;
  box-shadow: 0 6px 14px rgba(102, 179, 221, 0.16);
}

.addr-btn.ghost {
  color: var(--text-2);
  border-color: rgba(255, 255, 255, 0.95);
}

.hero-stats {
  position: relative;
  z-index: 1;
  display: flex;
  gap: 12px;
  flex-shrink: 0;
}

.hero-stat {
  min-width: 92px;
  padding: 12px 14px;
  border-radius: 18px;
  text-align: center;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 8px 20px rgba(96, 153, 190, 0.1);
}

.hero-stat strong {
  display: block;
  font-family: var(--font-serif);
  font-size: 17px;
  color: var(--brand-dark);
  letter-spacing: 0.4px;
  white-space: nowrap;
}

.hero-stat span {
  display: block;
  margin-top: 3px;
  font-size: 11px;
  color: var(--text-4);
}

.hall-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  margin-top: 18px;
}

.hall-card {
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 16px 18px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.84);
  border: 1px solid rgba(255, 255, 255, 0.96);
  box-shadow: 0 10px 28px rgba(96, 153, 190, 0.1);
  backdrop-filter: blur(10px);
}

.hall-badge {
  flex-shrink: 0;
  min-width: 52px;
  height: 38px;
  padding: 0 9px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.5px;
  background: linear-gradient(140deg, #8bcdf0, #5faedb);
  box-shadow: 0 5px 12px rgba(102, 179, 221, 0.3);
}

.hall-info {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.hall-info strong {
  font-size: 14.5px;
  color: var(--ink);
}

.hall-info span {
  font-size: 11.5px;
  color: var(--text-4);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.sched-panel {
  margin-top: 18px;
  padding: 24px 26px 22px;
  border-radius: 26px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 14px 38px rgba(96, 153, 190, 0.11);
  backdrop-filter: blur(12px);
}

.sched-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 14px;
}

.sched-sub {
  margin: 8px 0 0;
  font-size: 12.5px;
  color: var(--text-3);
}

.movie-select {
  width: 168px;
  flex-shrink: 0;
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

.sched-list {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sched-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px 16px;
  border-radius: 18px;
  background: linear-gradient(135deg, #f9fdff 0%, #f3fbff 100%);
  border: 1px solid #e4f3fc;
  transition: all 0.2s ease;
}

.sched-row:hover {
  border-color: #bfe3f6;
  background: #ffffff;
  box-shadow: 0 10px 24px rgba(96, 153, 190, 0.12);
  transform: translateY(-1px);
}

.sched-row.is-ended {
  opacity: 0.55;
  filter: grayscale(0.4);
}

.s-poster {
  width: 46px;
  height: 66px;
  border-radius: 9px;
  object-fit: cover;
  flex-shrink: 0;
  background: #e7f5fd;
  cursor: pointer;
  box-shadow: 0 5px 12px rgba(80, 130, 165, 0.18);
}

.s-main {
  flex: 1;
  min-width: 0;
}

.s-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink);
  cursor: pointer;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.18s;
}

.s-title:hover {
  color: var(--brand-dark);
}

.s-meta {
  margin-top: 6px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px;
  font-size: 11.5px;
  color: var(--text-4);
}

.chip {
  padding: 2px 9px;
  border-radius: 999px;
  background: #eaf7ff;
  border: 1px solid #d9eefb;
  color: var(--brand-dark);
  font-size: 11px;
}

.s-time {
  width: 78px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.s-time strong {
  font-family: var(--font-serif);
  font-size: 20px;
  color: var(--ink);
  letter-spacing: 0.5px;
}

.s-time span {
  font-size: 11px;
  color: var(--text-4);
}

.s-price {
  width: 62px;
  flex-shrink: 0;
  text-align: right;
  font-size: 17px;
  font-weight: 700;
  color: var(--gold-deep);
}

.s-remain {
  width: 72px;
  flex-shrink: 0;
  text-align: right;
  font-size: 12px;
  color: var(--text-3);
}

.s-btn {
  flex-shrink: 0;
  height: 34px;
  padding: 0 18px;
}

.sched-empty,
.sched-loading,
.cinema-empty {
  padding: 34px 0 12px;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 8px;
  color: var(--text-4);
}

@media (max-width: 1024px) {
  .venue-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}

@media (max-width: 900px) {
  .hall-row { grid-template-columns: 1fr; }
  .cinema-hero { flex-direction: column; align-items: flex-start; }
  .hero-stats { width: 100%; }
  .hero-stat { flex: 1; min-width: 0; }
}

@media (max-width: 720px) {
  .cinema-page { padding: 14px 0 32px; }
  .region-panel { padding: 16px 14px 14px; border-radius: 20px; }
  .region-head { flex-direction: column; gap: 12px; }
  .region-h1 { font-size: 21px; letter-spacing: 1px; }
  .region-sub { font-size: 12px; }
  .city-btn { padding: 7px 12px; border-radius: 13px; }
  .filter-row { gap: 8px; margin-top: 14px; padding-top: 12px; }
  .filter-item { flex: 1 1 calc(50% - 4px); min-width: 0; }
  .filter-label { display: none; }
  .filter-select { width: 100%; }
  .filter-summary { margin-left: 0; width: 100%; }
  .venue-grid { grid-template-columns: 1fr; gap: 9px; margin-top: 12px; }
  .venue-card { padding: 12px 13px; border-radius: 16px; }
  .venue-sub { display: none; }
  .cinema-hero { padding: 20px 16px; border-radius: 22px; gap: 14px; margin-top: 14px; }
  .cinema-title { font-size: 23px; letter-spacing: 1.2px; }
  .cinema-title span { display: block; margin: 4px 0 0; font-size: 13px; }
  .cinema-addr { font-size: 12.5px; margin: 9px 0 4px; }
  .cinema-subway { font-size: 11px; margin-bottom: 10px; }
  .hero-stats { gap: 8px; }
  .hero-stat { padding: 10px 6px; border-radius: 14px; }
  .hero-stat strong { font-size: 13.5px; }
  .hero-stat span { font-size: 10px; }
  .hall-row { margin-top: 14px; gap: 10px; }
  .hall-card { padding: 12px 14px; border-radius: 16px; }
  .sched-panel { padding: 16px 12px; border-radius: 20px; margin-top: 14px; }
  .sched-head { flex-direction: column; align-items: flex-start; gap: 12px; }
  .movie-select { width: 100%; }
  .sched-row { flex-wrap: wrap; gap: 8px 10px; padding: 12px 12px; border-radius: 16px; }
  .s-poster { width: 42px; height: 60px; }
  .s-main { flex: 1 1 calc(100% - 60px); }
  .s-time { width: auto; flex-direction: row; align-items: baseline; gap: 5px; margin-left: auto; }
  .s-time strong { font-size: 18px; }
  .s-price { width: auto; font-size: 16px; }
  .s-remain { width: auto; margin-left: auto; }
  .s-btn { width: 100%; height: 34px; }
}
</style>
