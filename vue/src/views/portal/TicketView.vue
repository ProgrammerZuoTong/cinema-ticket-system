<template>
  <div class="ticket-view container">
    <div v-if="ticket" class="tv-card">
      <div class="tv-head">
        <h1>光屿电影 · 电子票</h1>
        <span class="tv-badge" :class="'st-' + ticket.status">{{ ticket.statusText }}</span>
      </div>
      <img class="tv-qr" :src="ticket.qrImage" alt="电子票二维码" />
      <div class="tv-movie">{{ ticket.movieTitle }}</div>
      <div class="tv-line">{{ formatDateTime(ticket.startTime, 16) }} · {{ ticket.hallName }}</div>
      <div class="tv-line">{{ ticket.venueName }} {{ ticket.venueAddress }}</div>
      <div class="tv-line">座位：{{ ticket.seatInfo }}（{{ ticket.seatCount }} 张）</div>
      <div class="tv-line">金额：¥{{ formatMoney(ticket.amount) }}</div>
      <div class="tv-line">票号：{{ ticket.ticketNo }}</div>
      <div class="tv-line">订单号：{{ ticket.orderNo }}</div>
      <div class="tv-tip">请在影院闸机出示此二维码核验入场。</div>
      <router-link to="/my/orders" class="tv-link">查看我的票夹</router-link>
    </div>
    <div v-else-if="loading" class="tv-state">票据加载中…</div>
    <div v-else class="tv-state">
      <el-empty description="票据不存在或二维码已失效" :image-size="90" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getTicketByToken } from '../../api/portal'
import { formatDateTime, formatMoney } from '../../utils/format'

const route = useRoute()
const ticket = ref(null)
const loading = ref(true)

onMounted(async () => {
  try {
    const res = await getTicketByToken(route.query.token || '')
    ticket.value = res.data
  } catch (e) {
    ticket.value = null
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.ticket-view { padding: 40px 0 70px; display: flex; justify-content: center; }
.tv-card { width: 420px; max-width: 100%; background: #fff; border-radius: 24px; padding: 26px 24px; box-shadow: 0 24px 60px rgba(70, 125, 160, 0.18); display: flex; flex-direction: column; align-items: center; gap: 5px; }
.tv-head { width: 100%; display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px; }
.tv-head h1 { margin: 0; font-family: var(--font-serif); font-size: 19px; color: var(--ink); letter-spacing: 1px; }
.tv-badge { padding: 3px 12px; border-radius: 999px; font-size: 12px; background: #eef8ff; color: #3c7eab; }
.tv-badge.st-1 { background: #e6f7ee; color: #2e9e6b; }
.tv-badge.st-2 { background: #f0f2f5; color: #98a2ad; }
.tv-qr { width: 210px; height: 210px; margin: 8px 0; border: 1px solid #e2eff8; border-radius: 14px; }
.tv-movie { font-size: 17px; font-weight: 700; color: var(--ink); }
.tv-line { font-size: 12.5px; color: var(--text-2); text-align: center; }
.tv-tip { margin-top: 8px; font-size: 11.5px; color: var(--text-4); }
.tv-link { margin-top: 6px; font-size: 12.5px; color: var(--brand-dark); text-decoration: underline; }
.tv-state { padding: 80px 0; color: var(--text-3); }
</style>
