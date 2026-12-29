<template>
  <div class="page-card">
    <!-- 筛选栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <el-input
          v-model="query.orderNo"
          class="search-input"
          placeholder="搜索订单号"
          clearable
          :prefix-icon="Search"
          @keyup.enter="onSearch"
          @clear="onSearch"
        />
        <el-select v-model="query.status" class="status-select" placeholder="全部状态" @change="onSearch">
          <el-option label="全部状态" value="" />
          <el-option label="待支付" :value="0" />
          <el-option label="已支付" :value="1" />
          <el-option label="已退票" :value="2" />
          <el-option label="已完成" :value="3" />
          <el-option label="已取消" :value="4" />
        </el-select>
        <el-button type="primary" @click="onSearch">查询</el-button>
      </div>
    </div>

    <!-- 表格 -->
    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column prop="orderNo" label="订单号" min-width="196" />
      <el-table-column prop="movieTitle" label="电影" min-width="140" show-overflow-tooltip />
      <el-table-column prop="hallName" label="影厅" width="86" />
      <el-table-column prop="seatInfo" label="座位" min-width="170" show-overflow-tooltip />
      <el-table-column label="张数" width="70">
        <template #default="{ row }">{{ row.ticketCount }}张</template>
      </el-table-column>
      <el-table-column label="金额" width="98">
        <template #default="{ row }">
          <span class="amount-text">¥{{ formatMoney2(row.totalAmount) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="88">
        <template #default="{ row }">
          <span class="tag" :class="statusClass(row.status)">{{ row.statusText }}</span>
        </template>
      </el-table-column>
      <el-table-column label="下单时间" width="160">
        <template #default="{ row }">{{ formatDateTime(row.createTime, 16) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="76" fixed="right">
        <template #default="{ row }">
          <button type="button" class="link-btn blue" @click="openDetail(row)">详情</button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        background
        layout="total, sizes, prev, pager, next"
        :total="total"
        :page-sizes="[10, 20, 50]"
        @current-change="load"
        @size-change="onSizeChange"
      />
    </div>

    <!-- 订单详情 -->
    <el-dialog v-model="detailVisible" title="订单详情" width="560px">
      <div v-if="detail" class="detail-box">
        <div class="detail-row"><span class="d-label">订单号</span><span class="d-value">{{ detail.orderNo }}</span></div>
        <div class="detail-row">
          <span class="d-label">订单状态</span>
          <span class="d-value"><span class="tag" :class="statusClass(detail.status)">{{ detail.statusText }}</span></span>
        </div>
        <div class="detail-row"><span class="d-label">电影</span><span class="d-value strong">{{ detail.movieTitle }}</span></div>
        <div class="detail-row"><span class="d-label">影院</span><span class="d-value">{{ detail.venueName || '—' }}<template v-if="detail.venueAddress"> · {{ detail.venueAddress }}</template></span></div>
        <div class="detail-row"><span class="d-label">影厅</span><span class="d-value">{{ detail.hallName }}（{{ detail.hallType }} · {{ detail.version }}）</span></div>
        <div class="detail-row"><span class="d-label">场次时间</span><span class="d-value">{{ formatDateTime(detail.startTime, 16) }}</span></div>
        <div class="detail-row"><span class="d-label">座位</span><span class="d-value">{{ detail.seatInfo }}</span></div>
        <div class="detail-row"><span class="d-label">票数</span><span class="d-value">{{ detail.ticketCount }} 张</span></div>
        <div class="detail-row"><span class="d-label">订单金额</span><span class="d-value amount-text">¥{{ formatMoney2(detail.totalAmount) }}</span></div>
        <div class="detail-row"><span class="d-label">下单用户</span><span class="d-value">{{ detail.nickname }}（{{ detail.username }}）</span></div>
        <div class="detail-row"><span class="d-label">支付方式</span><span class="d-value">{{ payMethodText(detail.payMethod) }}</span></div>
        <div class="detail-row"><span class="d-label">下单时间</span><span class="d-value">{{ formatDateTime(detail.createTime, 19) }}</span></div>
        <div v-if="detail.payTime" class="detail-row"><span class="d-label">支付时间</span><span class="d-value">{{ formatDateTime(detail.payTime, 19) }}</span></div>
        <div v-if="detail.refundTime" class="detail-row"><span class="d-label">退票时间</span><span class="d-value">{{ formatDateTime(detail.refundTime, 19) }}</span></div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { getAdminOrders, getAdminOrderDetail } from '../../api/admin'
import { formatDateTime, formatMoney2 } from '../../utils/format'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 10, orderNo: '', status: '' })
const detailVisible = ref(false)
const detail = ref(null)

function statusClass(st) {
  return { 0: 'tag-orange', 1: 'tag-green', 2: 'tag-red', 3: 'tag-gray', 4: 'tag-gray' }[st] || 'tag-gray'
}

function payMethodText(m) {
  if (m === 'ALIPAY') return '支付宝'
  if (m === 'WECHAT') return '微信支付'
  return '—'
}

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.orderNo.trim()) params.orderNo = query.orderNo.trim()
    if (query.status !== '' && query.status !== null) params.status = query.status
    const res = await getAdminOrders(params)
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.page = 1
  load()
}

function onSizeChange() {
  query.page = 1
  load()
}

async function openDetail(row) {
  try {
    const res = await getAdminOrderDetail(row.orderNo)
    detail.value = res.data
    detailVisible.value = true
  } catch (e) {
    // ignore
  }
}

onMounted(load)
</script>

<style scoped>
.page-card {
  background: #fff;
  border-radius: 12px;
  padding: 18px 20px 16px;
  box-shadow: 0 1px 4px rgba(20, 24, 40, 0.04);
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.search-input {
  width: 230px;
}

.status-select {
  width: 130px;
}

.amount-text {
  color: var(--brand);
  font-weight: 700;
}

.link-btn {
  border: none;
  background: transparent;
  padding: 2px 4px;
  font-size: 13px;
  cursor: pointer;
}

.link-btn.blue {
  color: #5aa8d6;
}

.link-btn:hover {
  text-decoration: underline;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.detail-box {
  display: flex;
  flex-direction: column;
  gap: 11px;
  padding: 2px 4px 6px;
}

.detail-row {
  display: flex;
  align-items: flex-start;
  font-size: 13.5px;
  line-height: 1.5;
}

.d-label {
  width: 76px;
  flex-shrink: 0;
  color: #a4b8c7;
}

.d-value {
  flex: 1;
  color: #435d70;
  word-break: break-all;
}

.d-value.strong {
  font-weight: 600;
  color: var(--text-1);
}
</style>
