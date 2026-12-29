<template>
  <router-link :to="`/movies/${movie.id}`" class="movie-card">
    <div class="poster-wrap">
      <img :src="fileUrl(movie.poster)" :alt="movie.title" loading="lazy" :style="posterStyle" />
      <span class="badge-status" :class="movie.status === 1 ? 'is-showing' : 'is-presale'">
        {{ movie.status === 1 ? '热映' : '预售' }}
      </span>
      <span v-if="scoreText" class="badge-score">{{ scoreText }}</span>
    </div>
    <div class="movie-title">{{ movie.title }}</div>
    <div class="movie-genre">{{ genreText }}</div>
  </router-link>
</template>

<script setup>
import { computed } from 'vue'
import { fileUrl } from '../../utils/fileUrl'

const props = defineProps({
  movie: { type: Object, required: true }
})

const genreText = computed(() => {
  const c = props.movie.category || ''
  return c.split(',').filter(Boolean).join(' / ')
})

// 个别海报主体偏右/偏左，微调裁切位置避免标题被切
const posterStyle = computed(() => (props.movie.id === 1 ? { objectPosition: '32% center' } : null))

const scoreText = computed(() => {
  const s = Number(props.movie.score)
  return Number.isFinite(s) && s > 0 ? s.toFixed(1) : ''
})
</script>

<style scoped>
.movie-card {
  display: block;
  min-width: 0;
  border-radius: 20px;
  outline: none;
}

.poster-wrap {
  position: relative;
  width: 100%;
  aspect-ratio: 2 / 3;
  border-radius: 18px;
  overflow: hidden;
  background: linear-gradient(160deg, #eaf7fe, #d7eefa);
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 10px 26px rgba(92, 149, 185, 0.13);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
}

.poster-wrap img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center;
  transition: transform 0.45s ease;
}

/* 左上角状态角标：热映 / 预售 */
.badge-status {
  position: absolute;
  top: 10px;
  left: 10px;
  z-index: 1;
  height: 23px;
  line-height: 23px;
  padding: 0 10px;
  font-size: 11.5px;
  font-weight: 600;
  letter-spacing: 0.6px;
  color: #fff;
  border-radius: 999px;
  box-shadow: 0 4px 10px rgba(60, 110, 145, 0.2);
}

.badge-status.is-showing {
  background: linear-gradient(135deg, #ffc4a9 0%, #f39d8d 100%);
}

.badge-status.is-presale {
  background: linear-gradient(135deg, #ffe1a6 0%, #f5bf6a 100%);
  color: #74480f;
}

/* 右上角评分角标 */
.badge-score {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 1;
  min-width: 38px;
  padding: 2px 8px;
  text-align: center;
  font-size: 12px;
  line-height: 18px;
  font-weight: 700;
  letter-spacing: 0.2px;
  color: #9c6318;
  background: rgba(255, 253, 247, 0.94);
  border: 1px solid rgba(255, 255, 255, 0.95);
  border-radius: 999px;
  box-shadow: 0 4px 12px rgba(80, 125, 158, 0.18);
  backdrop-filter: blur(6px);
}

.movie-card:hover .poster-wrap {
  transform: translateY(-5px);
  box-shadow: 0 20px 38px rgba(84, 142, 178, 0.22);
}

.movie-card:hover .poster-wrap img {
  transform: scale(1.04);
}

.movie-title {
  margin-top: 11px;
  padding: 0 2px;
  font-size: 15px;
  font-weight: 600;
  color: var(--ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.2s;
}

.movie-card:hover .movie-title {
  color: var(--brand-dark);
}

.movie-genre {
  margin-top: 3px;
  padding: 0 2px;
  font-size: 12px;
  color: var(--text-4);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
