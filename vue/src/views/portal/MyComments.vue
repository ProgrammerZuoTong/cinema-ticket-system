<template>
  <div class="comments-page container">
    <h1 class="page-title">我的评价</h1>

    <div v-if="list.length" class="c-list">
      <div v-for="c in list" :key="c.id" class="c-card">
        <img class="c-poster" :src="fileUrl(c.moviePoster)" :alt="c.movieTitle" @click="goMovie(c.movieId)" />
        <div class="c-main">
          <div class="c-top">
            <span class="c-movie" @click="goMovie(c.movieId)">{{ c.movieTitle }}</span>
            <button type="button" class="del-btn" @click="onDelete(c)">删除</button>
          </div>
          <div class="c-second">
            <div class="c-rate-box">
              <el-rate :model-value="Number(c.rating) / 2" disabled allow-half size="small" />
              <span class="c-score">{{ formatMoney(c.rating) }}分</span>
            </div>
            <span class="c-date">{{ formatDateTime(c.createTime, 16) }}</span>
          </div>
          <p class="c-content">{{ c.content }}</p>
        </div>
      </div>
    </div>

    <div v-else-if="!loading" class="empty-wrap">
      <el-empty description="还没有发表过评价">
        <el-button type="primary" @click="router.push('/my/orders')">去评价看过的电影</el-button>
      </el-empty>
    </div>
    <div v-else class="loading-wrap">
      <el-icon class="is-loading"><Loading /></el-icon> 加载中...
    </div>

    <div v-if="total > 0" class="pager">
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
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { getMyComments, deleteComment } from '../../api/portal'
import { fileUrl } from '../../utils/fileUrl'
import { formatDateTime, formatMoney } from '../../utils/format'

const router = useRouter()
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(6)
const loading = ref(false)

function goMovie(id) {
  router.push(`/movies/${id}`)
}

async function load() {
  loading.value = true
  try {
    const res = await getMyComments({ page: page.value, size: size.value })
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

async function onDelete(c) {
  try {
    await ElMessageBox.confirm('确认删除这条评价？删除后不可恢复。', '删除评价', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteComment(c.id)
    ElMessage.success('评价已删除')
    if (list.value.length === 1 && page.value > 1) page.value -= 1
    load()
  } catch (e) {
    // ignore
  }
}

onMounted(load)
</script>

<style scoped>
.comments-page {
  padding: 34px 0 30px;
}

.page-title {
  margin: 0 0 20px;
  font-family: var(--font-serif);
  font-size: 28px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 2px;
}

.c-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.c-card {
  display: flex;
  gap: 18px;
  padding: 18px 22px;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.84);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 10px 28px rgba(96, 153, 190, 0.1);
  backdrop-filter: blur(10px);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.c-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 16px 36px rgba(96, 153, 190, 0.15);
}

.c-poster {
  width: 66px;
  height: 94px;
  border-radius: 12px;
  object-fit: cover;
  flex-shrink: 0;
  background: #e7f5fd;
  cursor: pointer;
  box-shadow: 0 6px 14px rgba(80, 130, 165, 0.18);
}

.c-main {
  flex: 1;
  min-width: 0;
}

.c-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.c-movie {
  font-size: 16px;
  font-weight: 600;
  color: var(--ink);
  cursor: pointer;
  transition: color 0.2s;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.c-movie:hover {
  color: var(--brand-dark);
}

.del-btn {
  flex-shrink: 0;
  border: none;
  background: var(--coral-soft);
  color: #c97575;
  font-size: 12.5px;
  cursor: pointer;
  padding: 4px 12px;
  border-radius: 999px;
  transition: all 0.18s ease;
}

.del-btn:hover {
  background: #ffe4e2;
  color: #b55d5d;
}

.c-second {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 7px;
  gap: 8px;
}

.c-rate-box {
  display: flex;
  align-items: center;
  gap: 5px;
}

.c-rate-box :deep(.el-rate__icon) {
  font-size: 15px;
  margin-right: 1px;
}

.c-rate-box :deep(.el-rate) {
  height: 20px;
}

.c-score {
  font-size: 13px;
  font-weight: 700;
  color: var(--gold-deep);
}

.c-date {
  font-size: 12px;
  color: var(--text-4);
}

.c-content {
  margin: 9px 0 0;
  padding: 10px 13px;
  border-radius: 12px;
  background: #f6fbff;
  border: 1px solid #ebf6fd;
  font-size: 13.5px;
  line-height: 1.75;
  color: var(--text-2);
  word-break: break-word;
}

.empty-wrap,
.loading-wrap {
  padding: 64px 0;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 8px;
  color: var(--text-4);
}

.pager {
  display: flex;
  justify-content: center;
  margin-top: 28px;
}

@media (max-width: 720px) {
  .comments-page { padding: 18px 0; }
  .page-title { font-size: 22px; margin-bottom: 14px; letter-spacing: 1px; }
  .c-card { padding: 14px; gap: 12px; border-radius: 18px; }
  .c-poster { width: 54px; height: 78px; border-radius: 10px; }
  .c-movie { font-size: 14.5px; }
  .c-content { padding: 8px 10px; font-size: 13px; }
}
</style>
