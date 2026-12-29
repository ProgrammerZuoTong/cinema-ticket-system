<template>
  <div class="pay-page container">
    <div v-if="order" class="pay-card">
      <h1 class="pay-title">订单支付</h1>

      <div class="pay-info">
        <div class="info-line"><span class="label">电影</span><span class="value strong">{{ order.movieTitle }}</span></div>
        <div class="info-line"><span class="label">影院</span><span class="value">{{ order.venueName || '光屿中心店' }}<template v-if="order.venueAddress"> · {{ order.venueAddress }}</template></span></div>
        <div class="info-line"><span class="label">影厅</span><span class="value">{{ order.hallName }}（{{ order.hallType }} · {{ order.version }}）</span></div>
        <div class="info-line"><span class="label">场次</span><span class="value">{{ formatDateTime(order.startTime, 16) }}</span></div>
        <div class="info-line"><span class="label">座位</span><span class="value">{{ order.seatInfo }}</span></div>
        <div class="info-line"><span class="label">订单号</span><span class="value mono">{{ order.orderNo }}</span></div>
      </div>

      <div class="pay-divider"></div>

      <div class="countdown-line">
        请在 <span class="countdown" :class="{ urgent: secondsLeft <= 60 }">{{ countdownText }}</span> 内完成支付
      </div>

      <div class="amount-row">
        <span class="amount-label">应付金额</span>
        <span class="amount-value">¥{{ formatMoney(order.totalAmount) }}</span>
      </div>

      <div class="method-list">
        <button type="button" class="method-btn" :class="{ active: payMethod === 'ALIPAY' }" @click="payMethod = 'ALIPAY'">
          <span class="method-icon alipay">支</span>
          <span>模拟支付宝</span>
        </button>
        <button type="button" class="method-btn" :class="{ active: payMethod === 'WECHAT' }" @click="payMethod = 'WECHAT'">
          <span class="method-icon wechat">微</span>
          <span>模拟微信支付</span>
        </button>
      </div>

      <el-button type="primary" class="pay-btn" :loading="paying" @click="doPay">
        立即支付 ¥{{ formatMoney(order.totalAmount) }}
      </el-button>
    </div>

    <div v-else class="pay-loading">
      <el-icon class="is-loading"><Loading /></el-icon> 正在加载订单...
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Loading } from '@element-plus/icons-vue'
import { getOrderDetail } from '../../api/portal'
import { payOrder } from '../../api/portal'
import { formatDateTime, formatMoney, formatCountdown } from '../../utils/format'

const route = useRoute()
const router = useRouter()

const order = ref(null)
const payMethod = ref('ALIPAY')
const paying = ref(false)
const secondsLeft = ref(0)
let timer = null

const countdownText = computed(() => formatCountdown(secondsLeft.value))

function startTimer() {
  stopTimer()
  timer = setInterval(() => {
    if (secondsLeft.value > 0) {
      secondsLeft.value--
      if (secondsLeft.value === 0) {
        stopTimer()
        ElMessage.warning('订单已超时，座位已释放，请重新选座')
        router.replace('/my/orders')
      }
    }
  }, 1000)
}

function stopTimer() {
  if (timer) {
    clearInterval(timer)
    timer = null
  }
}

async function load() {
  try {
    const res = await getOrderDetail(route.params.orderNo)
    const data = res.data
    if (data.status !== 0) {
      ElMessage.info('该订单已无需支付')
      router.replace('/my/orders')
      return
    }
    order.value = data
    secondsLeft.value = Math.max(0, Number(data.remainingSeconds || 0))
    if (secondsLeft.value <= 0) {
      ElMessage.warning('订单已超时，请重新选座')
      router.replace('/my/orders')
      return
    }
    startTimer()
  } catch (e) {
    router.replace('/my/orders')
  }
}

async function doPay() {
  if (paying.value) return
  paying.value = true
  try {
    await payOrder({ orderNo: order.value.orderNo, payMethod: payMethod.value })
    stopTimer()
    ElMessage.success('支付成功')
    router.replace('/my/orders')
  } catch (e) {
    // 拦截器已提示
  } finally {
    paying.value = false
  }
}

onMounted(load)
onBeforeUnmount(stopTimer)
</script>

<style scoped>
.pay-page {
  padding: 44px 0 30px;
}

.pay-card {
  position: relative;
  width: 560px;
  max-width: 100%;
  margin: 0 auto;
  padding: 34px 38px 36px;
  border-radius: 30px;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(255, 255, 255, 0.96);
  box-shadow: 0 26px 70px rgba(86, 145, 184, 0.2), inset 0 1px 0 #fff;
  backdrop-filter: blur(16px);
  overflow: hidden;
}

.pay-card::before {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  height: 6px;
  background: linear-gradient(90deg, #a9dff8, #7ac5eb 40%, #f7cf8c);
}

.pay-card::after {
  content: '';
  position: absolute;
  width: 240px;
  height: 240px;
  right: -110px;
  top: -100px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 226, 178, 0.5), transparent 68%);
  pointer-events: none;
}

.pay-title {
  position: relative;
  z-index: 1;
  margin: 0 0 22px;
  text-align: center;
  font-family: var(--font-serif);
  font-size: 26px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 2.5px;
}

.pay-info {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  gap: 11px;
  padding: 18px 20px;
  border-radius: 20px;
  background: linear-gradient(160deg, #f7fcff 0%, #f2fbff 100%);
  border: 1px solid #e4f3fc;
}

.info-line {
  display: flex;
  align-items: flex-start;
  font-size: 13.5px;
  line-height: 1.55;
}

.info-line .label {
  width: 56px;
  flex-shrink: 0;
  color: var(--text-4);
}

.info-line .value {
  color: var(--text-2);
  flex: 1;
  word-break: break-all;
}

.info-line .value.strong {
  font-weight: 600;
  color: var(--ink);
}

.info-line .value.mono {
  font-size: 12.5px;
  color: var(--text-3);
  letter-spacing: 0.3px;
}

.pay-divider {
  border-top: 1px dashed #d7ebf7;
  margin: 20px 0 16px;
}

.countdown-line {
  text-align: center;
  font-size: 13px;
  color: var(--text-3);
}

.countdown {
  display: inline-block;
  margin: 0 3px;
  padding: 1px 10px;
  border-radius: 999px;
  background: var(--brand-soft);
  color: var(--brand-dark);
  font-weight: 700;
  font-size: 14px;
  letter-spacing: 0.5px;
}

.countdown.urgent {
  background: var(--coral-soft);
  color: #c86868;
  animation: blink 1s infinite;
}

@keyframes blink {
  50% {
    opacity: 0.45;
  }
}

.amount-row {
  display: flex;
  align-items: baseline;
  justify-content: center;
  gap: 10px;
  margin: 16px 0 20px;
}

.amount-label {
  font-size: 13px;
  color: var(--text-3);
  letter-spacing: 0.5px;
}

.amount-value {
  font-family: var(--font-serif);
  font-size: 38px;
  font-weight: 700;
  color: var(--brand-dark);
  line-height: 1;
  letter-spacing: 0.5px;
}

.method-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

.method-btn {
  height: 54px;
  padding: 0 10px;
  border-radius: 16px;
  border: 1.5px solid #e0f0fa;
  background: rgba(255, 255, 255, 0.86);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 9px;
  font-size: 13.5px;
  color: var(--text-2);
  cursor: pointer;
  transition: all 0.2s ease;
}

.method-btn:hover {
  border-color: #a6d9f3;
  background: #fbfeff;
  transform: translateY(-1px);
}

.method-btn.active {
  border-color: var(--brand);
  background: linear-gradient(135deg, #f4fcff, #e6f6fe);
  color: var(--brand-dark);
  font-weight: 600;
  box-shadow: 0 8px 20px rgba(102, 179, 221, 0.16);
}

.method-icon {
  width: 26px;
  height: 26px;
  border-radius: 9px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: #fff;
  box-shadow: 0 4px 10px rgba(50, 100, 140, 0.15);
}

.method-icon.alipay {
  background: linear-gradient(135deg, #6db8f2, #3d8fe0);
}

.method-icon.wechat {
  background: linear-gradient(135deg, #86d9b2, #4cb98a);
}

.pay-btn {
  width: 100%;
  height: 50px;
  margin-top: 22px;
  border-radius: 999px !important;
  font-size: 15.5px;
  font-weight: 600;
  letter-spacing: 0.6px;
}

.pay-loading {
  padding: 110px 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: var(--text-4);
}

@media (max-width: 720px) {
  .pay-page { padding: 18px 0; }
  .pay-card { padding: 26px 18px 26px; border-radius: 24px; }
  .pay-title { font-size: 22px; margin-bottom: 16px; }
  .pay-info { padding: 14px 14px; border-radius: 16px; }
  .amount-value { font-size: 32px; }
  .method-btn { height: 50px; font-size: 12.5px; gap: 6px; }
}
</style>
