<template>
  <div class="seat-config">
    <div class="sc-head">
      <el-button class="back-btn" :icon="Back" @click="goBack">返回</el-button>
      <h2 class="sc-title">影厅座位配置 - {{ hallName }}</h2>
    </div>

    <div class="sc-card" v-loading="loading">
      <!-- 图例 -->
      <div class="sc-legend">
        <span class="legend-item"><i class="swatch t1"></i>普通</span>
        <span class="legend-item"><i class="swatch t2"></i>情侣</span>
        <span class="legend-item"><i class="swatch t3"></i>VIP</span>
        <span class="legend-item"><i class="swatch t0"></i>不可用</span>
      </div>

      <!-- 座位网格 -->
      <div class="sc-grid-wrap">
        <div class="sc-grid">
          <div v-for="r in rows" :key="r" class="sc-row">
            <span class="sc-row-label">{{ String.fromCharCode(64 + r) }}</span>
            <button
              v-for="c in cols"
              :key="c"
              type="button"
              class="sc-seat"
              :class="'type-' + typeOf(r, c)"
              @click="toggleType(r, c)"
            >
              {{ c }}
            </button>
          </div>
        </div>
      </div>

      <div class="sc-hint">点击座位可切换类型（普通→情侣→VIP→不可用→普通）</div>
      <div class="sc-actions">
        <el-button type="primary" class="save-btn" :loading="saving" @click="onSave">保存座位配置</el-button>
        <span class="sc-count">有效座位：{{ validCount }} / {{ rows * cols }} 座</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back } from '@element-plus/icons-vue'
import { getSeatConfig, saveSeatConfig } from '../../api/admin'

const route = useRoute()
const router = useRouter()

const hallId = computed(() => route.params.id)
const hallName = ref('')
const rows = ref(0)
const cols = ref(0)
const loading = ref(false)
const saving = ref(false)

// key: `${row}-${col}` -> seatType
const typeMap = reactive({})

const validCount = computed(() => {
  let n = 0
  for (let r = 1; r <= rows.value; r++) {
    for (let c = 1; c <= cols.value; c++) {
      const t = typeMap[`${r}-${c}`]
      if (t !== undefined && t !== 0) n++
    }
  }
  return n
})

function typeOf(r, c) {
  const t = typeMap[`${r}-${c}`]
  return t === undefined ? 1 : t
}

function toggleType(r, c) {
  const cur = typeOf(r, c)
  typeMap[`${r}-${c}`] = (cur + 1) % 4
}

async function load() {
  loading.value = true
  try {
    const res = await getSeatConfig(hallId.value)
    const d = res.data
    hallName.value = d.hallName
    rows.value = d.rows
    cols.value = d.cols
    Object.keys(typeMap).forEach((k) => delete typeMap[k])
    for (const s of d.seats || []) {
      typeMap[`${s.rowNum}-${s.colNum}`] = s.seatType
    }
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

async function onSave() {
  const seats = []
  for (let r = 1; r <= rows.value; r++) {
    for (let c = 1; c <= cols.value; c++) {
      seats.push({ rowNum: r, colNum: c, seatType: typeOf(r, c) })
    }
  }
  saving.value = true
  try {
    const res = await saveSeatConfig(hallId.value, { seats })
    const d = res.data
    Object.keys(typeMap).forEach((k) => delete typeMap[k])
    for (const s of d.seats || []) {
      typeMap[`${s.rowNum}-${s.colNum}`] = s.seatType
    }
    ElMessage.success('座位配置已保存')
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

function goBack() {
  router.push('/admin/halls')
}

watch(hallId, (val, old) => {
  if (val && val !== old) load()
})

onMounted(load)
</script>

<style scoped>
.seat-config {
  padding-bottom: 8px;
}

.sc-head {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 16px;
}

.back-btn {
  border-radius: 999px !important;
  border-color: #d9ecf8 !important;
  background: rgba(255, 255, 255, 0.86) !important;
  color: var(--text-2) !important;
  box-shadow: 0 4px 12px rgba(96, 153, 190, 0.08);
}

.back-btn:hover {
  color: var(--brand-dark) !important;
  border-color: #a9d7ef !important;
  background: var(--brand-soft) !important;
}

.sc-title {
  margin: 0;
  font-family: var(--font-serif);
  font-size: 21px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 1.2px;
}

.sc-card {
  min-height: 340px;
  padding: 26px 28px 22px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(255, 255, 255, 0.96);
  box-shadow: 0 14px 38px rgba(96, 153, 190, 0.12);
  backdrop-filter: blur(12px);
}

.sc-legend {
  display: flex;
  align-items: center;
  gap: 24px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 13px;
  color: var(--text-2);
}

.swatch {
  width: 20px;
  height: 20px;
  border-radius: 6px;
  display: inline-block;
}

.swatch.t1 { background: #a9dcf5; }
.swatch.t2 { background: #f8bfd3; }
.swatch.t3 { background: #ffe09b; }
.swatch.t0 { background: #e7edf2; }

.sc-grid-wrap {
  overflow-x: auto;
  padding: 12px 14px 14px;
  border-radius: 18px;
  background: linear-gradient(160deg, #f8fdff 0%, #f2fbff 100%);
  border: 1px solid #ebf7fe;
}

.sc-grid {
  width: max-content;
  margin: 0 auto;
}

.sc-row {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 7px;
}

.sc-row:last-child {
  margin-bottom: 0;
}

.sc-row-label {
  width: 18px;
  flex-shrink: 0;
  text-align: center;
  font-size: 12px;
  color: var(--text-4);
}

.sc-seat {
  width: 30px;
  height: 30px;
  padding: 0;
  border: 1px solid transparent;
  border-radius: 9px;
  font-size: 11.5px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: transform 0.14s ease, box-shadow 0.14s ease;
  user-select: none;
}

.sc-seat:hover {
  transform: translateY(-2px);
  box-shadow: 0 5px 12px rgba(96, 153, 190, 0.22);
}

.sc-seat.type-1 {
  background: #a9dcf5;
  border-color: #8bcdf0;
  color: #2f6f97;
}
.sc-seat.type-2 {
  background: #f8bfd3;
  border-color: #f0a4be;
  color: #964262;
}
.sc-seat.type-3 {
  background: #ffe09b;
  border-color: #f4cd79;
  color: #7d5210;
}
.sc-seat.type-0 {
  background: #e7edf2;
  border-color: #dbe5ec;
  color: #9aabb8;
}

.sc-hint {
  margin: 16px 0 16px;
  font-size: 12.5px;
  color: var(--text-3);
}

.sc-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

.save-btn {
  height: 40px;
  padding: 0 24px;
  border-radius: 999px;
}

.sc-count {
  font-size: 12.5px;
  color: var(--text-3);
}

@media (max-width: 720px) {
  .sc-head { gap: 10px; margin-bottom: 12px; }
  .sc-title { font-size: 17px; }
  .sc-card { padding: 16px 12px 16px; border-radius: 20px; }
  .sc-legend { gap: 12px 16px; margin-bottom: 12px; }
  .sc-grid-wrap { padding: 10px 8px; border-radius: 14px; }
}
</style>
