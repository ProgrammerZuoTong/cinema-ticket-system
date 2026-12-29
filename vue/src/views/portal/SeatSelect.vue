<template>
  <div class="seat-page container">
    <div v-if="seatMap" class="seat-card">
      <!-- 场次信息 -->
      <div class="seat-head">
        <h1 class="movie-name">{{ seatMap.movieTitle }}</h1>
        <div class="info-row">
          <span v-if="seatMap.venueName" class="info-chip venue-chip">{{ seatMap.venueName }}</span>
          <span class="info-chip">{{ seatMap.hallName }}</span>
          <span class="info-chip">{{ seatMap.hallType }}</span>
          <span class="info-text">{{ formatDateTime(seatMap.startTime, 16) }}</span>
          <span class="info-price">¥{{ formatMoney(minSeatPrice) }} 起/张</span>
        </div>
      </div>

      <!-- 图例 -->
      <div class="legend">
        <span class="legend-item"><i class="swatch sw-available"></i>可选</span>
        <span class="legend-item"><i class="swatch sw-selected"></i>已选</span>
        <span class="legend-item"><i class="swatch sw-couple"></i>情侣座</span>
        <span class="legend-item"><i class="swatch sw-vip"></i>VIP 座</span>
        <span class="legend-item"><i class="swatch sw-locked"></i>锁定</span>
        <span class="legend-item"><i class="swatch sw-sold"></i>已售</span>
        <span class="legend-item"><i class="swatch sw-unavailable"></i>不可用</span>
      </div>
      <p class="price-tip">不同排区与座位类型价格不同：前排/后排通常更实惠，情侣座、VIP 座略有加价，结算以所选座位单价合计为准。</p>

      <!-- 银幕 -->
      <div class="screen-wrap">
        <div class="screen-bar"></div>
        <div class="screen-text">银幕</div>
      </div>

      <!-- 座位图 -->
      <div class="seat-scroll">
        <div class="seat-grid">
          <div class="grid-row col-header">
            <span class="row-label"></span>
            <div class="seat-cells" :style="{ gridTemplateColumns: `repeat(${seatMap.cols}, 30px)` }">
              <span v-for="c in seatMap.cols" :key="c" class="col-no">{{ c }}</span>
            </div>
          </div>
          <div v-for="row in rowList" :key="row.rowNum" class="grid-row">
            <span class="row-label">{{ row.label }}</span>
            <div class="seat-cells" :style="{ gridTemplateColumns: `repeat(${seatMap.cols}, 30px)` }">
              <template v-for="col in seatMap.cols" :key="col">
                <button
                  v-if="row.map[col]"
                  type="button"
                  class="seat"
                  :class="seatClass(row.map[col])"
                  :disabled="!isSelectable(row.map[col])"
                  :aria-label="`${row.map[col].rowLabel}排${col}座${seatTypeText(row.map[col])}`"
                  :title="`${row.map[col].rowLabel}排${col}座${seatTypeText(row.map[col])} ¥${formatMoney(row.map[col].price)}`"
                  @click="toggleSeat(row.map[col])"
                >
                  {{ col }}
                </button>
                <span v-else class="seat-placeholder"></span>
              </template>
            </div>
          </div>
        </div>
      </div>

      <!-- 底部合计栏 -->
      <div class="seat-summary">
        <div class="picked-list">
          <template v-if="selectedSeats.length">
            <span v-for="s in selectedSeats" :key="s.id" class="picked-chip" @click="removeSeat(s.id)">
              {{ seatLabel(s) }} <i class="chip-x">×</i>
            </span>
          </template>
          <span v-else class="picked-empty">请选择座位</span>
        </div>
        <div class="summary-right">
          <div class="total-box">
            <span class="total-label">合计：</span>
            <span class="total-price">¥{{ formatMoney(totalAmount) }}</span>
          </div>
          <el-button type="primary" class="confirm-btn" :loading="submitting" :disabled="!selectedSeats.length" @click="confirm">
            确认选座（{{ selectedSeats.length }}张）
          </el-button>
        </div>
      </div>
    </div>

    <div v-else-if="errorMsg" class="seat-error">
      <el-empty :description="errorMsg" :image-size="110">
        <el-button type="primary" @click="router.push('/movies')">去挑选其他电影</el-button>
      </el-empty>
    </div>
    <div v-else class="seat-loading">
      <el-icon class="is-loading"><Loading /></el-icon> 正在加载座位图...
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { getSeatMap, createOrder } from '../../api/portal'
import { formatDateTime, formatMoney } from '../../utils/format'

const route = useRoute()
const router = useRouter()

const seatMap = ref(null)
const selectedIds = ref([])
const submitting = ref(false)
const errorMsg = ref('')

const rowList = computed(() => {
  if (!seatMap.value) return []
  const rows = []
  for (let r = 1; r <= seatMap.value.rows; r++) {
    const map = {}
    for (const s of seatMap.value.seats) {
      if (s.rowNum === r) map[s.colNum] = s
    }
    rows.push({ rowNum: r, label: String.fromCharCode(64 + r), map })
  }
  return rows
})

const selectedSeats = computed(() => {
  if (!seatMap.value) return []
  return seatMap.value.seats
    .filter((s) => selectedIds.value.includes(s.id))
    .sort((a, b) => a.rowNum - b.rowNum || a.colNum - b.colNum)
})

const totalAmount = computed(() => selectedSeats.value.reduce((sum, s) => sum + Number(s.price || seatMap.value?.price || 0), 0))
const minSeatPrice = computed(() => {
  const list = (seatMap.value?.seats || []).filter((s) => s.seatType !== 0).map((s) => Number(s.price)).filter((n) => n > 0)
  return list.length ? Math.min(...list) : Number(seatMap.value?.price || 0)
})

function isSelectable(seat) {
  return seat.status === 0 && seat.seatType !== 0
}

function seatClass(seat) {
  if (seat.seatType === 0) return 'is-unavailable'
  if (selectedIds.value.includes(seat.id)) return 'is-selected'
  if (seat.status === 2) return 'is-sold'
  if (seat.status === 1) return 'is-locked'
  if (seat.seatType === 2) return 'is-couple'
  if (seat.seatType === 3) return 'is-vip'
  return 'is-available'
}

function seatTypeText(seat) {
  if (seat.seatType === 2) return '（情侣座）'
  if (seat.seatType === 3) return '（VIP 座）'
  return ''
}

function seatLabel(seat) {
  return `${seat.rowLabel}排${seat.colNum}座`
}

function toggleSeat(seat) {
  if (!isSelectable(seat)) return
  const idx = selectedIds.value.indexOf(seat.id)
  if (idx >= 0) {
    selectedIds.value.splice(idx, 1)
  } else {
    if (selectedIds.value.length >= 10) {
      ElMessage.warning('单笔订单最多选择 10 个座位')
      return
    }
    selectedIds.value.push(seat.id)
  }
}

function removeSeat(id) {
  const idx = selectedIds.value.indexOf(id)
  if (idx >= 0) selectedIds.value.splice(idx, 1)
}

async function load() {
  errorMsg.value = ''
  try {
    const res = await getSeatMap(route.params.scheduleId)
    seatMap.value = res.data
  } catch (e) {
    errorMsg.value = e?.message || '场次信息加载失败'
  }
}

async function confirm() {
  if (!selectedSeats.value.length) {
    ElMessage.warning('请先选择座位')
    return
  }
  submitting.value = true
  try {
    const res = await createOrder({
      scheduleId: Number(route.params.scheduleId),
      seatIds: selectedSeats.value.map((s) => s.id)
    })
    ElMessage.success('座位已锁定，请在 15 分钟内完成支付')
    router.push(`/pay/${res.data.orderNo}`)
  } catch (e) {
    // 座位被抢占等错误：重新加载座位图
    selectedIds.value = []
    await load()
  } finally {
    submitting.value = false
  }
}

onMounted(load)

watch(
  () => route.params.scheduleId,
  (val, old) => {
    if (val && val !== old) {
      selectedIds.value = []
      load()
    }
  }
)
</script>

<style scoped>
.seat-page {
  padding: 30px 0 24px;
}

.seat-card {
  padding: 28px 32px 24px;
  border-radius: 28px;
  background: rgba(255, 255, 255, 0.84);
  border: 1px solid rgba(255, 255, 255, 0.96);
  box-shadow: 0 20px 52px rgba(90, 150, 188, 0.16), inset 0 1px 0 #fff;
  backdrop-filter: blur(14px);
}

.seat-head {
  text-align: center;
}

.movie-name {
  margin: 0;
  font-family: var(--font-serif);
  font-size: 26px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 2px;
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  margin-top: 12px;
  font-size: 13px;
  flex-wrap: wrap;
}

.info-chip {
  padding: 3px 12px;
  border-radius: 999px;
  background: #f1faff;
  border: 1px solid #e0f2fc;
  color: var(--text-2);
  font-size: 12.5px;
}

.info-text {
  color: var(--text-3);
}

.info-price {
  color: var(--gold-deep);
  font-weight: 700;
}

.legend {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 20px;
  margin-top: 20px;
  font-size: 12.5px;
  color: var(--text-3);
  flex-wrap: wrap;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.price-tip {
  margin: 10px 0 0;
  text-align: center;
  font-size: 12px;
  color: var(--text-4);
}

.swatch {
  width: 15px;
  height: 15px;
  border-radius: 5px;
  display: inline-block;
}

.sw-available {
  background: #e3f4fe;
  border: 1px solid #9bd3f2;
}
.sw-selected {
  background: linear-gradient(135deg, #8ccdf0, #5faedb);
}
.sw-couple {
  background: #ffeef3;
  border: 1px solid #f8c9d7;
}
.sw-vip {
  background: #fff3dd;
  border: 1px solid #f2d29e;
}
.sw-locked {
  background: #ffe9cf;
  border: 1px solid #f2d0a0;
}
.sw-sold {
  background: #e7eff5;
  border: 1px solid #d8e4ec;
}
.sw-unavailable {
  background: #f4f8fb;
  border: 1px solid #e4edf3;
}

.screen-wrap {
  width: 480px;
  max-width: 74%;
  margin: 22px auto 18px;
  text-align: center;
}

.screen-bar {
  height: 6px;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(174, 220, 244, 0), #9ed7f3 20%, #66b3dd 50%, #9ed7f3 80%, rgba(174, 220, 244, 0));
  box-shadow: 0 4px 16px rgba(102, 179, 221, 0.36);
}

.screen-text {
  margin-top: 7px;
  font-size: 11.5px;
  color: var(--sky-600);
  letter-spacing: 6px;
  opacity: 0.75;
}

.seat-scroll {
  overflow-x: auto;
  padding: 6px 0 8px;
}

.seat-grid {
  width: max-content;
  margin: 0 auto;
}

.grid-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 9px;
}

.row-label {
  width: 16px;
  flex-shrink: 0;
  text-align: center;
  font-size: 12px;
  color: var(--text-4);
}

.col-header {
  margin-bottom: 7px;
}

.col-no {
  width: 30px;
  text-align: center;
  font-size: 11.5px;
  color: var(--text-4);
}

.seat-cells {
  display: grid;
  gap: 8px;
}

.seat {
  width: 30px;
  height: 30px;
  border: 1px solid transparent;
  border-radius: 9px;
  font-size: 11.5px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  transition: transform 0.14s ease, box-shadow 0.14s ease, background 0.14s ease;
  user-select: none;
}

.seat.is-available {
  background: #e3f4fe;
  border-color: #9bd3f2;
  color: #3a82af;
  cursor: pointer;
}

.seat.is-vip {
  background: #fff3dd;
  border-color: #f2d29e;
  color: #ad7422;
  cursor: pointer;
}

.seat.is-couple {
  background: #ffeef3;
  border-color: #f8c9d7;
  color: #c2607a;
  cursor: pointer;
}

.seat.is-available:hover,
.seat.is-vip:hover,
.seat.is-couple:hover {
  transform: translateY(-2px) scale(1.06);
  box-shadow: 0 6px 14px rgba(102, 179, 221, 0.25);
}

.seat.is-selected {
  background: linear-gradient(135deg, #8ccdf0 0%, #5faedb 100%);
  border-color: transparent;
  color: #fff;
  cursor: pointer;
  box-shadow: 0 6px 14px rgba(102, 179, 221, 0.45);
  transform: scale(1.05);
}

.seat.is-locked {
  background: #ffe9cf;
  border-color: #f1d2a8;
  color: #b17a28;
  cursor: not-allowed;
}

.seat.is-sold {
  background: #e7eff5;
  border-color: #dbe6ed;
  color: #bccbd6;
  cursor: not-allowed;
}

.seat.is-unavailable {
  background: #f4f8fb;
  border-color: #edf4f8;
  color: #cfdce5;
  cursor: not-allowed;
}

.seat-placeholder {
  width: 30px;
  height: 30px;
}

.seat-summary {
  margin-top: 18px;
  padding-top: 18px;
  border-top: 1px dashed #d9edf9;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
}

.picked-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  min-height: 32px;
  align-items: center;
  flex: 1;
}

.picked-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 5px 12px;
  border-radius: 999px;
  border: 1px solid #bfe3f6;
  background: #eef9ff;
  color: var(--brand-dark);
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
  transition: background 0.15s ease;
}

.picked-chip:hover {
  background: #e0f3fd;
}

.chip-x {
  font-style: normal;
  font-size: 14px;
  line-height: 1;
  margin-left: 2px;
}

.picked-empty {
  font-size: 13px;
  color: var(--text-4);
}

.summary-right {
  display: flex;
  align-items: center;
  gap: 18px;
  flex-shrink: 0;
}

.total-box {
  display: flex;
  align-items: baseline;
}

.total-label {
  font-size: 13px;
  color: var(--text-3);
}

.total-price {
  font-family: var(--font-serif);
  font-size: 29px;
  font-weight: 700;
  color: var(--brand-dark);
  line-height: 1;
}

.confirm-btn {
  height: 44px;
  padding: 0 28px;
  border-radius: 999px;
  font-size: 14.5px;
  font-weight: 600;
}

.seat-error,
.seat-loading {
  padding: 86px 0;
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 8px;
  color: var(--text-4);
  background: rgba(255, 255, 255, 0.8);
  border-radius: 24px;
  border: 1px solid rgba(255, 255, 255, 0.95);
}

@media (max-width: 720px) {
  .seat-page { padding: 14px 0 14px; }
  .seat-card { padding: 18px 12px 16px; border-radius: 22px; }
  .movie-name { font-size: 21px; letter-spacing: 1px; }
  .info-row { gap: 6px; margin-top: 9px; }
  .legend { gap: 10px 14px; margin-top: 14px; font-size: 12px; }
  .screen-wrap { margin: 16px auto 12px; max-width: 86%; }
  .seat-summary { flex-direction: column; align-items: stretch; gap: 14px; margin-top: 14px; padding-top: 14px; }
  .summary-right { justify-content: space-between; }
  .confirm-btn { padding: 0 20px; }
  .total-price { font-size: 25px; }
}
</style>
