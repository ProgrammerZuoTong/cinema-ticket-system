<template>
  <div class="page-card">
    <div class="toolbar">
      <div class="toolbar-left">
        <el-select v-model="query.module" placeholder="全部模块" clearable style="width: 140px" @change="onSearch">
          <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
        </el-select>
        <el-input
          v-model="query.keyword"
          class="search-input"
          placeholder="操作人 / 对象 / 摘要"
          clearable
          :prefix-icon="Search"
          @keyup.enter="onSearch"
          @clear="onSearch"
        />
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          style="width: 250px"
          @change="onSearch"
        />
        <el-button type="primary" @click="onSearch">查询</el-button>
        <el-button @click="onReset">重置</el-button>
      </div>
    </div>

    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column label="操作时间" width="168">
        <template #default="{ row }">{{ formatDateTime(row.createTime, 16) }}</template>
      </el-table-column>
      <el-table-column label="操作人" width="130">
        <template #default="{ row }">
          <span class="operator">{{ row.operatorName || '—' }}</span>
          <span v-if="row.operatorId" class="operator-id">#{{ row.operatorId }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="module" label="模块" width="106">
        <template #default="{ row }">
          <span class="tag tag-blue">{{ row.module }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="action" label="动作" width="118">
        <template #default="{ row }">
          <span class="tag tag-gold">{{ row.action }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="targetId" label="对象" width="88">
        <template #default="{ row }">{{ row.targetId || '—' }}</template>
      </el-table-column>
      <el-table-column prop="detail" label="操作摘要" min-width="260" show-overflow-tooltip>
        <template #default="{ row }">{{ row.detail || '—' }}</template>
      </el-table-column>
      <el-table-column prop="ip" label="IP" width="130">
        <template #default="{ row }">{{ row.ip || '—' }}</template>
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
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { getAuditLogs } from '../../api/admin'
import { formatDateTime } from '../../utils/format'

const modules = ['电影管理', '分类管理', '城市管理', '门店管理', '影厅管理', '排片管理', '用户管理', '评价管理']
const list = ref([])
const total = ref(0)
const loading = ref(false)
const dateRange = ref([])
const query = reactive({ page: 1, size: 10, module: '', keyword: '' })

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.module) params.module = query.module
    if (query.keyword.trim()) params.keyword = query.keyword.trim()
    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    const res = await getAuditLogs(params)
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function onSearch() {
  query.page = 1
  load()
}

function onReset() {
  query.module = ''
  query.keyword = ''
  dateRange.value = []
  query.page = 1
  load()
}

function onSizeChange() {
  query.page = 1
  load()
}

onMounted(load)
</script>

<style scoped>
.page-card {
  padding: 20px 22px 18px;
  border-radius: 22px !important;
  background: rgba(255, 255, 255, 0.86) !important;
  border: 1px solid rgba(255, 255, 255, 0.95) !important;
  box-shadow: 0 12px 34px rgba(96, 153, 190, 0.11) !important;
  backdrop-filter: blur(12px);
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.search-input {
  width: 210px;
}

.operator {
  font-weight: 600;
  color: var(--ink);
}

.operator-id {
  margin-left: 4px;
  font-size: 11px;
  color: var(--text-4);
}

.tag-gold {
  background: var(--gold-soft);
  color: var(--gold-deep);
}

.pager {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 720px) {
  .page-card { padding: 14px 12px 14px; border-radius: 18px !important; }
  .toolbar-left { gap: 8px; }
  .search-input { width: 100%; }
}
</style>
