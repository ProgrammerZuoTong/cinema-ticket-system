<template>
  <div class="ticket-page">
    <div class="page-card gate-card">
      <div class="toolbar-title">闸机核验 / 出票</div>
      <p class="gate-sub">扫描观众电子票二维码，或手动输入票号 / 二维码令牌，核验后自动标记为已核验。</p>
      <div class="gate-row">
        <el-input v-model="code" size="large" clearable placeholder="扫码结果 / 票号 / 令牌" @keyup.enter="onVerify" />
        <el-button type="primary" size="large" :loading="verifying" @click="onVerify">核验</el-button>
      </div>
      <div v-if="result" class="gate-result" :class="'st-' + result.status">
        <div class="gr-title">{{ result.message || result.statusText }}</div>
        <div class="gr-line">{{ result.movieTitle }} · {{ result.hallName }}</div>
        <div class="gr-line">{{ formatDateTime(result.startTime, 16) }}</div>
        <div class="gr-line">座位：{{ result.seatInfo }}（{{ result.seatCount }} 张）</div>
        <div class="gr-line">票号：{{ result.ticketNo }}　订单号：{{ result.orderNo }}</div>
      </div>
      <div v-else-if="gateError" class="gate-result st-2">
        <div class="gr-title">核验未通过</div>
        <div class="gr-line">{{ gateError }}</div>
      </div>
    </div>

    <div class="page-card">
      <div class="toolbar">
        <div class="toolbar-title">票据记录</div>
        <div class="toolbar-actions">
          <el-select v-model="query.status" clearable placeholder="全部状态" style="width: 130px" @change="load">
            <el-option label="未核验" :value="0" />
            <el-option label="已核验" :value="1" />
            <el-option label="已作废" :value="2" />
          </el-select>
          <el-input v-model="query.keyword" clearable placeholder="票号 / 订单号" style="width: 200px" @keyup.enter="search" @clear="search" />
          <el-button type="primary" @click="search">查询</el-button>
        </div>
      </div>
      <el-table :data="list" v-loading="loading" style="width: 100%">
        <el-table-column prop="ticketNo" label="票号" min-width="190" />
        <el-table-column prop="orderNo" label="订单号" min-width="190" />
        <el-table-column prop="movieTitle" label="影片" min-width="140" />
        <el-table-column prop="seatInfo" label="座位" min-width="130" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 0 ? 'tag-blue' : (row.status === 1 ? 'tag-green' : 'tag-gray')">{{ row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="出票时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createTime, 16) }}</template>
        </el-table-column>
        <el-table-column label="核验时间" width="160">
          <template #default="{ row }">{{ row.checkTime ? formatDateTime(row.checkTime, 16) : '—' }}</template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.page" background layout="total, prev, pager, next" :total="total" :page-size="query.size" @current-change="load" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getAdminTickets, verifyTicket } from '../../api/admin'
import { formatDateTime } from '../../utils/format'

const code = ref('')
const verifying = ref(false)
const result = ref(null)
const gateError = ref('')
const list = ref([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ page: 1, size: 10, status: '', keyword: '' })

async function onVerify() {
  if (!code.value.trim()) return ElMessage.warning('请扫码或输入票号')
  verifying.value = true
  gateError.value = ''
  try {
    const res = await verifyTicket(code.value.trim())
    result.value = res.data
    ElMessage.success(res.data?.message || '核验成功')
    load()
  } catch (e) {
    result.value = null
    gateError.value = e?.message || '核验未通过'
  } finally {
    verifying.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.status !== '' && query.status !== null) params.status = query.status
    if (query.keyword.trim()) params.keyword = query.keyword.trim()
    const res = await getAdminTickets(params)
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  load()
}

onMounted(load)
</script>

<style scoped>
.ticket-page { display: flex; flex-direction: column; gap: 16px; }
.page-card { background: #fff; border-radius: 12px; padding: 18px 20px; box-shadow: 0 1px 4px rgba(20, 24, 40, 0.04); }
.gate-card { background: linear-gradient(135deg, #eef9ff 0%, #f8fcff 60%, #fff8ee 100%); border: 1px solid #dbeefb; }
.toolbar-title { font-size: 16px; font-weight: 700; color: var(--ink); }
.gate-sub { margin: 6px 0 14px; font-size: 12.5px; color: var(--text-3); }
.gate-row { display: flex; gap: 10px; max-width: 620px; }
.gate-result { margin-top: 16px; padding: 14px 16px; border-radius: 12px; background: #fff; border: 1px solid #d9eefb; }
.gate-result.st-1 { border-color: #bfe8d4; background: #f2fbf6; }
.gate-result.st-2 { border-color: #e2e6ea; background: #f7f8fa; }
.gr-title { font-size: 15px; font-weight: 700; color: var(--ink); margin-bottom: 6px; }
.gr-line { font-size: 12.5px; color: var(--text-2); line-height: 1.9; }
.toolbar { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 14px; flex-wrap: wrap; }
.toolbar-actions { display: flex; gap: 10px; align-items: center; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.tag { display: inline-block; padding: 3px 10px; border-radius: 999px; font-size: 12px; }
.tag-blue { background: #eaf7ff; color: #3c7eab; }
.tag-green { background: #e6f7ee; color: #2e9e6b; }
.tag-gray { background: #f0f2f5; color: #98a2ad; }
</style>
