<template>
  <div class="orders-page container">
    <h1 class="page-title">我的订单</h1>

    <!-- 状态筛选 Tab -->
    <div class="tabs-card">
      <button
        v-for="t in tabs"
        :key="String(t.value)"
        type="button"
        class="tab-btn"
        :class="{ active: String(status) === String(t.value) }"
        @click="switchTab(t.value)"
      >
        {{ t.label }}
      </button>
    </div>

    <!-- 订单列表 -->
    <div v-if="orders.length" class="order-list">
      <div v-for="o in orders" :key="o.id" class="order-card">
        <img class="o-poster" :src="fileUrl(o.moviePoster)" :alt="o.movieTitle" @click="goMovie(o.movieId)" />
        <div class="o-main">
          <div class="o-title" @click="goMovie(o.movieId)">{{ o.movieTitle }}</div>
          <div class="o-no">订单号：{{ o.orderNo }}</div>
          <div class="o-meta">
            <span class="meta-item"><el-icon><Clock /></el-icon>{{ formatDateTime(o.startTime, 16) }}</span>
            <span class="meta-item"><el-icon><Location /></el-icon>{{ o.venueName ? o.venueName + ' · ' : '' }}{{ o.hallName }}</span>
            <span class="meta-item"><el-icon><Tickets /></el-icon>{{ o.seatInfo }}</span>
          </div>
        </div>
        <div class="o-right">
          <div class="o-right-top">
            <span class="tag" :class="tagClass(o.status)">{{ o.statusText }}</span>
            <div v-if="o.status === 0" class="remain-tip">剩余 {{ formatCountdown(remainingOf(o)) }} 自动取消</div>
          </div>
          <div class="o-right-bottom">
            <div class="o-amount">
              <span class="o-count">{{ o.ticketCount }}张</span>
              <span class="o-total">¥{{ formatMoney(o.totalAmount) }}</span>
            </div>
            <div class="o-actions">
              <template v-if="o.status === 0">
                <el-button type="primary" size="small" class="act-btn" @click="goPay(o)">去支付</el-button>
                <el-button size="small" class="act-btn act-plain" @click="onCancel(o)">取消订单</el-button>
              </template>
              <template v-else-if="o.status === 1">
                <el-button size="small" class="act-btn act-ticket" @click="openTicket(o)">出票/电子票</el-button>
                <el-button v-if="o.canRefund" size="small" class="act-btn act-amber" @click="onRefund(o)">退票</el-button>
              </template>
              <template v-else-if="o.status === 3">
                <el-button size="small" class="act-btn act-ticket" @click="openTicket(o)">电子票</el-button>
                <el-button v-if="o.canComment" type="primary" size="small" class="act-btn" @click="goComment(o)">评价</el-button>
                <span v-else-if="o.commented" class="reviewed-tag">已评价</span>
              </template>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-else-if="!loading" class="empty-wrap">
      <el-empty description="暂无相关订单">
        <el-button type="primary" @click="router.push('/movies')">去挑选电影</el-button>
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

    <el-dialog v-model="ticketVisible" title="电子票" width="420px" class="ticket-dialog">
      <div v-if="ticket" class="ticket-box">
        <div class="tk-head">光屿电影 · 电子票</div>
        <img class="tk-qr" :src="ticket.qrImage" alt="电子票二维码" />
        <div class="tk-no">票号：{{ ticket.ticketNo }}</div>
        <div class="tk-order">订单号：{{ ticket.orderNo }}</div>
        <div class="tk-movie">{{ ticket.movieTitle }}</div>
        <div class="tk-line">{{ formatDateTime(ticket.startTime, 16) }} · {{ ticket.hallName }}</div>
        <div class="tk-line">{{ ticket.venueName }} {{ ticket.venueAddress }}</div>
        <div class="tk-line">座位：{{ ticket.seatInfo }}（{{ ticket.seatCount }} 张）</div>
        <div class="tk-line">金额：¥{{ formatMoney(ticket.amount) }}</div>
        <div class="tk-status" :class="'st-' + ticket.status">{{ ticket.statusText }}</div>
        <div class="tk-tip">请持二维码到影院闸机扫码核验入场；管理员可在后台「出票核验」中输入票号测试。</div>
        <a class="tk-link" :href="ticket.qrContent" target="_blank" rel="noopener">打开票据链接</a>
      </div>
      <div v-else class="tk-loading">正在出票…</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Clock, Location, Tickets, Loading } from '@element-plus/icons-vue'
import { getMyOrders, cancelOrder, refundOrder, issueTicket } from '../../api/portal'
import { fileUrl } from '../../utils/fileUrl'
import { formatDateTime, formatMoney, formatCountdown } from '../../utils/format'

const ticketVisible = ref(false)
const ticket = ref(null)

async function openTicket(o) {
  ticket.value = null
  ticketVisible.value = true
  try {
    const res = await issueTicket(o.orderNo)
    ticket.value = res.data
    o.ticketed = true
    o.ticketNo = res.data.ticketNo
    o.ticketStatus = res.data.status
  } catch (e) {
    ticketVisible.value = false
  }
}

const route = useRoute()
const router = useRouter()

const tabs = [
  { label: '全部', value: '' },
  { label: '待支付', value: 0 },
  { label: '已支付', value: 1 },
  { label: '已退票', value: 2 },
  { label: '已完成', value: 3 },
  { label: '已取消', value: 4 }
]

const orders = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(6)
const status = ref('')
const loading = ref(false)

// 待支付倒计时
const loadedAt = ref(Date.now())
const nowTick = ref(Date.now())
let tickTimer = null
let zeroReloading = false
let lastZeroReloadAt = 0

function readQuery() {
  const s = route.query.status
  status.value = s === undefined || s === '' ? '' : Number(s)
  page.value = route.query.page ? Math.max(1, Number(route.query.page) || 1) : 1
}

function switchTab(val) {
  const q = {}
  if (val !== '') q.status = val
  router.replace({ path: '/my/orders', query: q })
}

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (status.value !== '') params.status = status.value
    const res = await getMyOrders(params)
    orders.value = res.data.records || []
    total.value = res.data.total || 0
    loadedAt.value = Date.now()
    nowTick.value = Date.now()
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

function remainingOf(o) {
  const elapsed = Math.floor((nowTick.value - loadedAt.value) / 1000)
  return Math.max(0, Number(o.remainingSeconds || 0) - elapsed)
}

function tagClass(st) {
  return {
    0: 'tag-orange',
    1: 'tag-green',
    2: 'tag-red',
    3: 'tag-gray',
    4: 'tag-gray'
  }[st] || 'tag-gray'
}

function goMovie(id) {
  router.push(`/movies/${id}`)
}

function goPay(o) {
  router.push(`/pay/${o.orderNo}`)
}

function goComment(o) {
  router.push({ path: `/movies/${o.movieId}`, query: { comment: '1', orderNo: o.orderNo } })
}

async function onCancel(o) {
  try {
    await ElMessageBox.confirm('确认取消该订单吗？取消后座位将被释放。', '取消订单', {
      confirmButtonText: '确认取消',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await cancelOrder(o.orderNo)
    ElMessage.success('订单已取消')
    load()
  } catch (e) {
    // ignore
  }
}

async function onRefund(o) {
  try {
    await ElMessageBox.confirm('确认退票吗？退票后座位将被释放，款项将原路退回。', '申请退票', {
      confirmButtonText: '确认退票',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await refundOrder(o.orderNo)
    ElMessage.success('退票成功')
    load()
  } catch (e) {
    // ignore
  }
}

function startTick() {
  stopTick()
  tickTimer = setInterval(() => {
    nowTick.value = Date.now()
    const pendings = orders.value.filter((o) => o.status === 0)
    if (pendings.length && pendings.every((o) => remainingOf(o) <= 0)) {
      // 倒计时归零后最多每 5 秒刷新一次，等待后端定时任务把订单置为已取消
      if (!zeroReloading && Date.now() - lastZeroReloadAt > 5000) {
        zeroReloading = true
        lastZeroReloadAt = Date.now()
        load().finally(() => {
          zeroReloading = false
        })
      }
    }
  }, 1000)
}

function stopTick() {
  if (tickTimer) {
    clearInterval(tickTimer)
    tickTimer = null
  }
}

watch(
  () => route.query,
  () => {
    if (route.path !== '/my/orders') return
    readQuery()
    load()
  }
)

onMounted(() => {
  readQuery()
  load()
  startTick()
})

onBeforeUnmount(stopTick)
</script>

<style scoped>
.orders-page {
  padding: 34px 0 28px;
}

.page-title {
  margin: 0 0 20px;
  font-family: var(--font-serif);
  font-size: 28px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 2px;
}

.tabs-card {
  display: flex;
  align-items: center;
  gap: 6px;
  min-height: 56px;
  padding: 7px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.82);
  border: 1px solid rgba(255, 255, 255, 0.95);
  box-shadow: 0 10px 28px rgba(96, 153, 190, 0.1);
  backdrop-filter: blur(12px);
  overflow-x: auto;
}

.tab-btn {
  position: relative;
  flex-shrink: 0;
  height: 40px;
  padding: 0 19px;
  border: none;
  border-radius: 999px;
  background: transparent;
  font-size: 13.5px;
  color: var(--text-2);
  cursor: pointer;
  transition: all 0.2s ease;
}

.tab-btn:hover {
  color: var(--brand-dark);
  background: #f1faff;
}

.tab-btn.active {
  color: #fff;
  font-weight: 600;
  background: linear-gradient(135deg, #86cdf0 0%, #66b3dd 58%, #5aa8d6 100%);
  box-shadow: 0 6px 16px rgba(102, 179, 221, 0.3);
}

.tab-btn.active::after {
  content: none;
}

.order-list {
  margin-top: 18px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.order-card {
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

.order-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 16px 38px rgba(96, 153, 190, 0.16);
}

.o-poster {
  width: 66px;
  height: 94px;
  border-radius: 12px;
  object-fit: cover;
  flex-shrink: 0;
  background: #e7f5fd;
  cursor: pointer;
  box-shadow: 0 6px 14px rgba(80, 130, 165, 0.18);
}

.o-main {
  flex: 1;
  min-width: 0;
}

.o-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink);
  cursor: pointer;
  transition: color 0.2s;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.o-title:hover {
  color: var(--brand-dark);
}

.o-no {
  margin-top: 5px;
  font-size: 12px;
  color: var(--text-4);
  letter-spacing: 0.2px;
}

.o-meta {
  margin-top: 12px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 18px;
  font-size: 12.5px;
  color: var(--text-2);
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.meta-item .el-icon {
  font-size: 14px;
  color: var(--sky-500);
}

.o-right {
  flex-shrink: 0;
  min-width: 158px;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: space-between;
  gap: 10px;
}

.o-right-top {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 5px;
}

.remain-tip {
  font-size: 11.5px;
  color: var(--gold-deep);
  background: var(--gold-soft);
  padding: 1px 8px;
  border-radius: 999px;
}

.o-right-bottom {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 9px;
}

.o-amount {
  display: flex;
  align-items: baseline;
  gap: 7px;
}

.o-count {
  font-size: 12px;
  color: var(--text-4);
}

.o-total {
  font-family: var(--font-serif);
  font-size: 24px;
  font-weight: 700;
  color: var(--brand-dark);
  line-height: 1;
}

.o-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 28px;
}

.act-btn {
  height: 30px;
  padding: 0 16px;
  border-radius: 999px;
  font-size: 12.5px;
}

.act-btn + .act-btn {
  margin-left: 0;
}

.act-plain {
  color: var(--text-2);
  border-color: #d9ebf6;
  background: #fff;
}

.act-plain:hover {
  color: var(--brand-dark);
  border-color: #a9d7ef;
  background: var(--brand-soft);
}

.act-amber {
  background: linear-gradient(135deg, #ffd9a0, #f2bd6a);
  border-color: transparent;
  color: #74480f;
  font-weight: 600;
}

.act-amber:hover,
.act-amber:focus {
  background: linear-gradient(135deg, #ffe2b4, #f6c77b);
  border-color: transparent;
  color: #6a3f0c;
}

.reviewed-tag {
  display: inline-flex;
  align-items: center;
  height: 30px;
  padding: 0 15px;
  border-radius: 999px;
  border: 1px solid #c9efe4;
  background: var(--mint-soft);
  color: #2f8e77;
  font-size: 12.5px;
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

.act-btn.act-ticket {
  background: #eef8ff;
  border-color: #bfe3f6;
  color: #3c7eab;
}

.ticket-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 6px 4px 2px;
}
.tk-head {
  font-family: var(--font-serif);
  font-size: 18px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 1px;
}
.tk-qr {
  width: 200px;
  height: 200px;
  border-radius: 14px;
  background: #fff;
  border: 1px solid #e2eff8;
  margin: 8px 0 4px;
}
.tk-no, .tk-order { font-size: 12px; color: var(--text-3); }
.tk-movie { margin-top: 6px; font-size: 16px; font-weight: 700; color: var(--ink); }
.tk-line { font-size: 12.5px; color: var(--text-2); text-align: center; }
.tk-status {
  margin-top: 6px;
  padding: 3px 12px;
  border-radius: 999px;
  font-size: 12px;
  background: #eef8ff;
  color: #3c7eab;
}
.tk-status.st-1 { background: #e6f7ee; color: #2e9e6b; }
.tk-status.st-2 { background: #f0f2f5; color: #98a2ad; }
.tk-tip { margin-top: 6px; font-size: 11.5px; color: var(--text-4); text-align: center; line-height: 1.6; }
.tk-link { font-size: 12px; color: var(--brand-dark); text-decoration: underline; margin-top: 4px; }
.tk-loading { padding: 30px 0; text-align: center; color: var(--text-3); }

@media (max-width: 720px) {
  .orders-page { padding: 18px 0; }
  .page-title { font-size: 22px; margin-bottom: 14px; letter-spacing: 1px; }
  .tabs-card { min-height: 50px; padding: 5px 7px; gap: 4px; }
  .tab-btn { height: 36px; padding: 0 13px; font-size: 12.5px; }
  .order-list { margin-top: 14px; gap: 12px; }
  .order-card { flex-wrap: wrap; padding: 14px; gap: 12px; border-radius: 18px; }
  .o-poster { width: 56px; height: 80px; border-radius: 10px; }
  .o-main { flex: 1; min-width: calc(100% - 72px); }
  .o-title { font-size: 14.5px; }
  .o-meta { gap: 5px 11px; margin-top: 9px; font-size: 12px; }
  .o-right { flex-direction: row; align-items: center; justify-content: space-between; width: 100%; min-width: 0; border-top: 1px dashed #e1f1fa; padding-top: 10px; }
  .o-right-top { align-items: flex-start; }
  .o-right-bottom { flex-direction: row; align-items: center; gap: 12px; }
  .o-total { font-size: 21px; }
}
</style>
