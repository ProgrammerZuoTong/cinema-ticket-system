<template>
  <Teleport to="body">
    <transition name="city-fade">
      <div v-if="modelValue" ref="maskRef" class="city-mask" tabindex="-1" @click.self="close" @keydown.esc="close">
        <section class="city-modal" role="dialog" aria-modal="true" aria-label="选择城市">
          <header class="city-head">
            <div>
              <p class="city-eyebrow">CITY · 选择地区</p>
              <h2 class="city-title">选择城市</h2>
              <p class="city-current">
                当前：{{ region.cityName }}
                <template v-if="region.venue"> · {{ region.venue.name }}（{{ region.venue.district }}）</template>
              </p>
            </div>
            <button type="button" class="city-close" aria-label="关闭城市选择" @click="close">
              <svg viewBox="0 0 24 24" width="17" height="17" aria-hidden="true">
                <path d="M6 6l12 12M18 6L6 18" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" fill="none" />
              </svg>
            </button>
          </header>

          <div class="city-search">
            <el-input
              v-model="keyword"
              placeholder="搜索城市名称或拼音首字母，如 上海 / S"
              clearable
              :prefix-icon="Search"
              class="city-input"
            />
          </div>

          <div class="city-body">
            <template v-if="!kw">
              <section class="city-section">
                <h3 class="sec-title">热门城市</h3>
                <div class="hot-grid">
                  <button
                    v-for="c in region.regions"
                    :key="c.code"
                    type="button"
                    class="hot-city"
                    :class="{ active: c.code === region.cityCode }"
                    @click="pick(c)"
                  >
                    <span class="hot-name">{{ c.name }}</span>
                    <span class="hot-meta">{{ c.districts.length }} 个行政区</span>
                  </button>
                </div>
              </section>

              <section class="city-section">
                <h3 class="sec-title">按拼音首字母</h3>
                <div class="letter-list">
                  <div v-for="g in grouped" :key="g.letter" class="letter-row">
                    <span class="letter-badge">{{ g.letter }}</span>
                    <div class="letter-cities">
                      <button
                        v-for="c in g.cities"
                        :key="c.code"
                        type="button"
                        class="letter-city"
                        :class="{ active: c.code === region.cityCode }"
                        @click="pick(c)"
                      >
                        {{ c.name }}
                        <em v-if="c.code === region.cityCode">当前</em>
                      </button>
                    </div>
                  </div>
                </div>
              </section>
            </template>

            <template v-else>
              <div v-if="filtered.length" class="letter-list">
                <div class="letter-row">
                  <span class="letter-badge">{{ kw.slice(0, 1) }}</span>
                  <div class="letter-cities">
                    <button
                      v-for="c in filtered"
                      :key="c.code"
                      type="button"
                      class="letter-city"
                      :class="{ active: c.code === region.cityCode }"
                      @click="pick(c)"
                    >
                      {{ c.name }}
                      <em>{{ c.districts.map((d) => d.name).join(' / ') }}</em>
                    </button>
                  </div>
                </div>
              </div>
              <el-empty v-else description="没有找到匹配的城市" :image-size="76" />
            </template>
          </div>

          <footer class="city-foot">
            <el-icon><LocationFilled /></el-icon>
            <span>切换城市后，影院页与影片场次会自动定位到该城市的门店与地址。</span>
          </footer>
        </section>
      </div>
    </transition>
  </Teleport>
</template>

<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, LocationFilled } from '@element-plus/icons-vue'
import { useRegionStore } from '../../stores/useRegionStore'

const props = defineProps({
  modelValue: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue'])

const region = useRegionStore()
const keyword = ref('')
const picking = ref(false)
const maskRef = ref(null)

const kw = computed(() => keyword.value.trim())
const filtered = computed(() => {
  const k = kw.value.toLowerCase()
  if (!k) return []
  return region.regions.filter((c) => c.name.includes(kw.value) || (c.initial || '').toLowerCase() === k || (c.code || '').includes(k))
})
const grouped = computed(() => {
  const map = new Map()
  for (const c of region.regions) {
    const letter = (c.initial || '#').toUpperCase()
    if (!map.has(letter)) map.set(letter, [])
    map.get(letter).push(c)
  }
  return [...map.entries()]
    .sort((a, b) => a[0].localeCompare(b[0]))
    .map(([letter, cities]) => ({ letter, cities }))
})

watch(
  () => props.modelValue,
  async (open) => {
    if (!open) return
    keyword.value = ''
    nextTick(() => maskRef.value?.focus())
    if (!region.regions.length) {
      try {
        await region.loadRegions()
      } catch (e) {
        // 忽略
      }
    }
  }
)

function close() {
  emit('update:modelValue', false)
}

async function pick(c) {
  if (picking.value) return
  if (c.code === region.cityCode && region.venue) {
    close()
    return
  }
  picking.value = true
  try {
    const target = await region.selectCity(c.code)
    ElMessage.success(target ? `已切换到${c.name} · ${target.name}` : `已切换到${c.name}`)
    close()
  } catch (e) {
    ElMessage.warning('城市切换失败，请稍后重试')
  } finally {
    picking.value = false
  }
}
</script>

<style scoped>
.city-mask {
  position: fixed;
  inset: 0;
  z-index: 4200;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: rgba(36, 61, 80, 0.34);
  backdrop-filter: blur(6px);
}

.city-modal {
  width: min(620px, 100%);
  max-height: min(84vh, 680px);
  display: flex;
  flex-direction: column;
  border-radius: 26px;
  overflow: hidden;
  background: linear-gradient(180deg, #ffffff 0%, #f7fcff 100%);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 30px 80px rgba(45, 88, 122, 0.28);
}

.city-head {
  position: relative;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 24px 26px 16px;
  background:
    radial-gradient(280px 150px at 92% 0%, rgba(255, 232, 188, 0.9), transparent 70%),
    linear-gradient(135deg, #e9f8ff 0%, #f6fcff 70%);
}

.city-eyebrow {
  margin: 0 0 6px;
  font-size: 10px;
  letter-spacing: 2.6px;
  font-weight: 600;
  color: var(--brand-dark);
}

.city-title {
  margin: 0;
  font-family: var(--font-serif);
  font-size: 24px;
  letter-spacing: 1.5px;
  color: var(--ink);
}

.city-current {
  margin: 7px 0 0;
  font-size: 12.5px;
  color: var(--text-3);
}

.city-close {
  width: 34px;
  height: 34px;
  flex-shrink: 0;
  border: 1px solid rgba(190, 226, 244, 0.9);
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.85);
  color: var(--text-2);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s ease;
}
.city-close:hover {
  color: var(--brand-dark);
  border-color: #9fd5f2;
  transform: rotate(90deg);
}

.city-search {
  padding: 4px 26px 12px;
  background: #f6fcff;
}
.city-input :deep(.el-input__wrapper) {
  border-radius: 14px;
  background: #fff;
  box-shadow: 0 0 0 1px rgba(190, 226, 244, 0.85) inset, 0 6px 16px rgba(102, 179, 221, 0.08);
}

.city-body {
  flex: 1;
  overflow-y: auto;
  padding: 6px 26px 16px;
}

.city-section + .city-section {
  margin-top: 18px;
}

.sec-title {
  margin: 0 0 10px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 1px;
  color: var(--text-3);
}

.hot-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.hot-city {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  padding: 11px 6px;
  border-radius: 15px;
  border: 1px solid #e3f2fb;
  background: rgba(255, 255, 255, 0.9);
  cursor: pointer;
  transition: all 0.2s ease;
}
.hot-city:hover {
  border-color: #a5d8f4;
  background: #fff;
  transform: translateY(-1px);
  box-shadow: 0 8px 18px rgba(102, 179, 221, 0.16);
}
.hot-name {
  font-size: 14.5px;
  font-weight: 600;
  color: var(--ink);
}
.hot-meta {
  font-size: 10.5px;
  color: var(--text-4);
}
.hot-city.active {
  border-color: transparent;
  background: linear-gradient(135deg, #8bcdf0 0%, #66b3dd 100%);
  box-shadow: 0 10px 20px rgba(102, 179, 221, 0.32);
}
.hot-city.active .hot-name,
.hot-city.active .hot-meta {
  color: #fff;
}

.letter-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.letter-row {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.letter-badge {
  width: 30px;
  height: 30px;
  flex-shrink: 0;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-serif);
  font-size: 14px;
  font-weight: 700;
  color: var(--brand-dark);
  background: #eaf7ff;
  border: 1px solid #d9eefb;
}

.letter-cities {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 1px;
}

.letter-city {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 14px;
  border-radius: 999px;
  border: 1px solid #e3f2fb;
  background: #fff;
  color: var(--text-1);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}
.letter-city em {
  font-style: normal;
  font-size: 10.5px;
  color: var(--text-4);
}
.letter-city:hover {
  color: var(--brand-dark);
  border-color: #a5d8f4;
  background: #f4fbff;
}
.letter-city.active {
  color: #fff;
  border-color: transparent;
  background: linear-gradient(135deg, #82c9ec, #5faedb);
  box-shadow: 0 6px 14px rgba(102, 179, 221, 0.3);
}
.letter-city.active em {
  color: rgba(255, 255, 255, 0.86);
}

.city-foot {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 12px 26px 15px;
  border-top: 1px solid #eaf6fd;
  background: #fbfeff;
  font-size: 11.5px;
  color: var(--text-4);
}

.city-fade-enter-active,
.city-fade-leave-active {
  transition: opacity 0.2s ease;
}
.city-fade-enter-active .city-modal,
.city-fade-leave-active .city-modal {
  transition: transform 0.22s cubic-bezier(0.2, 0.8, 0.3, 1), opacity 0.2s ease;
}
.city-fade-enter-from,
.city-fade-leave-to {
  opacity: 0;
}
.city-fade-enter-from .city-modal,
.city-fade-leave-to .city-modal {
  opacity: 0;
  transform: translateY(14px) scale(0.97);
}

@media (max-width: 560px) {
  .city-modal { max-height: 88vh; border-radius: 22px; }
  .city-head { padding: 18px 16px 12px; }
  .city-search { padding: 4px 16px 10px; }
  .city-body { padding: 4px 16px 12px; }
  .city-foot { padding: 10px 16px 12px; }
  .hot-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .city-title { font-size: 21px; }
}
</style>
