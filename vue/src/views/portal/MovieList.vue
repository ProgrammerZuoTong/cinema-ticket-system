<template>
  <div class="movie-list container">
    <h1 class="page-title">全部电影</h1>

    <!-- 筛选区 -->
    <div class="filter-card">
      <el-input
        v-model="query.keyword"
        class="f-search"
        placeholder="搜索电影名、导演、演员..."
        clearable
        :prefix-icon="Search"
        @keyup.enter="applyFilter"
        @clear="applyFilter"
      />
      <el-select v-model="query.category" class="f-select" placeholder="全部分类" @change="applyFilter">
        <el-option label="全部分类" value="" />
        <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.name" />
      </el-select>
      <el-select v-model="query.status" class="f-select" placeholder="全部状态" @change="applyFilter">
        <el-option label="全部状态" value="" />
        <el-option label="正在热映" :value="1" />
        <el-option label="即将上映" :value="0" />
      </el-select>
      <el-select v-model="query.sort" class="f-select f-sort" placeholder="排序方式" @change="applyFilter">
        <el-option label="排序方式" value="default" />
        <el-option label="评分最高" value="score" />
        <el-option label="热度最高" value="heat" />
        <el-option label="最新上映" value="release" />
      </el-select>
    </div>

    <!-- 电影网格 -->
    <div v-if="records.length" class="grid">
      <MovieCard v-for="m in records" :key="m.id" :movie="m" />
    </div>
    <div v-else-if="!loading" class="empty-wrap">
      <el-empty description="没有找到符合条件的电影">
        <el-button type="primary" @click="resetFilter">重置筛选</el-button>
      </el-empty>
    </div>
    <div v-else class="loading-wrap">
      <el-icon class="is-loading"><Loading /></el-icon>
      <span>加载中...</span>
    </div>

    <!-- 分页 -->
    <div v-if="total > 0" class="pager">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        background
        layout="total, sizes, prev, pager, next"
        :total="total"
        :page-sizes="[20, 40, 60]"
        @current-change="loadMovies"
        @size-change="onSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Search, Loading } from '@element-plus/icons-vue'
import MovieCard from '../../components/common/MovieCard.vue'
import { getCategories, getMovies } from '../../api/portal'

const route = useRoute()
const router = useRouter()

const categories = ref([])
const records = ref([])
const total = ref(0)
const loading = ref(false)

const query = reactive({
  page: 1,
  size: 20,
  keyword: '',
  category: '',
  status: '',
  sort: 'default'
})

function readQuery() {
  query.keyword = route.query.keyword ? String(route.query.keyword) : ''
  query.category = route.query.category ? String(route.query.category) : ''
  query.status = route.query.status !== undefined && route.query.status !== '' ? Number(route.query.status) : ''
  query.sort = route.query.sort ? String(route.query.sort) : 'default'
  query.page = route.query.page ? Math.max(1, Number(route.query.page) || 1) : 1
  query.size = route.query.size ? Number(route.query.size) || 20 : 20
}

function syncUrl() {
  const q = {}
  if (query.keyword) q.keyword = query.keyword
  if (query.category) q.category = query.category
  if (query.status !== '' && query.status !== null) q.status = query.status
  if (query.sort && query.sort !== 'default') q.sort = query.sort
  if (query.page > 1) q.page = query.page
  if (query.size !== 20) q.size = query.size
  router.replace({ path: '/movies', query: q })
}

function applyFilter() {
  query.page = 1
  syncUrl()
}

function resetFilter() {
  query.keyword = ''
  query.category = ''
  query.status = ''
  query.sort = 'default'
  query.page = 1
  syncUrl()
}

function onSizeChange() {
  query.page = 1
  syncUrl()
}

async function loadMovies() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size, sort: query.sort }
    if (query.keyword) params.keyword = query.keyword.trim()
    if (query.category) params.category = query.category
    if (query.status !== '' && query.status !== null) params.status = query.status
    const res = await getMovies(params)
    records.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    const res = await getCategories()
    categories.value = res.data || []
  } catch (e) {
    // ignore
  }
}

watch(
  () => route.query,
  () => {
    if (route.path !== '/movies') return
    readQuery()
    loadMovies()
  }
)

onMounted(() => {
  readQuery()
  loadCategories()
  loadMovies()
})
</script>

<style scoped>
.movie-list {
  position: relative;
  padding-top: 34px;
}

.page-title {
  margin: 0 0 20px;
  font-family: var(--font-serif);
  font-size: 28px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 2px;
}

.filter-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 14px 36px rgba(96, 153, 190, 0.12), inset 0 1px 0 #fff;
  backdrop-filter: blur(14px);
}

.f-search {
  flex: 1;
}

.f-select {
  width: 132px;
  flex-shrink: 0;
}

.f-sort {
  width: 132px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 26px 20px;
  margin-top: 28px;
}

.empty-wrap,
.loading-wrap {
  padding: 72px 0;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 8px;
  color: var(--text-4);
}

.empty-wrap :deep(.el-empty) {
  padding: 28px 0;
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 38px;
}

@media (max-width: 720px) {
  .movie-list { padding-top: 18px; }
  .page-title { font-size: 22px; margin-bottom: 14px; letter-spacing: 1px; }
  .filter-card { flex-wrap: wrap; padding: 12px; gap: 9px; border-radius: 18px; }
  .f-search { flex: 1 1 100%; width: 100%; }
  .f-select, .f-sort { flex: 1 1 calc(33.33% - 6px); width: auto; min-width: 0; }
  .grid { grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 18px 10px; margin-top: 18px; }
  .pager { margin-top: 24px; overflow-x: auto; }
}
</style>
