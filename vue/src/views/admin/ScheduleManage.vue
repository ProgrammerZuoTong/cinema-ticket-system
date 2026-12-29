<template>
  <div class="page-card">
    <!-- 筛选栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="→"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          class="date-range"
          @change="onFilterChange"
        />
        <el-select v-model="query.venueId" class="venue-select" placeholder="全部门店" clearable filterable @change="onFilterChange">
          <el-option v-for="v in venueOptions" :key="v.id" :label="`${v.cityName} · ${v.name}`" :value="v.id" />
        </el-select>
        <el-select v-model="query.status" class="status-select" placeholder="全部状态" @change="onFilterChange">
          <el-option label="全部状态" value="" />
          <el-option label="可售" :value="1" />
          <el-option label="已取消" :value="0" />
          <el-option label="已结束" :value="2" />
        </el-select>
      </div>
      <el-button type="primary" :icon="Plus" @click="openAdd">新增排片</el-button>
    </div>

    <!-- 表格 -->
    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column label="电影" min-width="200">
        <template #default="{ row }">
          <div class="movie-cell">
            <img class="movie-thumb" :src="fileUrl(row.moviePoster)" :alt="row.movieTitle" />
            <span class="movie-name">{{ row.movieTitle }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="影厅" width="150">
        <template #default="{ row }">
          <div class="venue-name">{{ row.venueName || '光屿中心店' }}</div>
          <div class="hall-name">{{ row.hallName }}</div>
          <div class="hall-type">{{ row.hallType }}</div>
        </template>
      </el-table-column>
      <el-table-column label="开场时间" width="158">
        <template #default="{ row }">{{ formatDateTime(row.startTime, 16) }}</template>
      </el-table-column>
      <el-table-column label="版本" width="82">
        <template #default="{ row }">
          <span class="ver-pill">{{ row.version }}</span>
        </template>
      </el-table-column>
      <el-table-column label="票价" width="96">
        <template #default="{ row }">
          <span class="price-text">¥{{ Number(row.price).toFixed(2) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="售出" width="140">
        <template #default="{ row }">
          <div class="sold-cell">
            <div class="sold-track">
              <div class="sold-fill" :style="{ width: soldPercent(row) + '%' }"></div>
            </div>
            <span class="sold-text">{{ row.soldSeats }}/{{ row.totalSeats }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="92">
        <template #default="{ row }">
          <span class="tag" :class="statusClass(row.status)">{{ row.statusText }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="84">
        <template #default="{ row }">
          <button v-if="row.status === 1" type="button" class="link-btn red" @click="onCancel(row)">取消</button>
          <span v-else class="dash">—</span>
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

    <!-- 新增排片 -->
    <el-dialog v-model="dialog.visible" title="新增排片" width="520px" :close-on-click-modal="false">
      <el-form label-width="82px">
        <el-form-item label="电影" required>
          <el-select v-model="form.movieId" filterable placeholder="请选择电影" style="width: 100%">
            <el-option v-for="m in movieOptions" :key="m.id" :label="`${m.title}（${m.duration}分钟）`" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="影厅" required>
          <el-select v-model="form.hallId" placeholder="请选择影厅" style="width: 100%">
            <el-option
              v-for="h in hallOptions"
              :key="h.id"
              :label="`${h.venueName ? h.venueName + ' · ' : ''}${h.name}（${h.validSeats}座）`"
              :value="h.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="开场时间" required>
          <el-date-picker
            v-model="form.startTime"
            type="datetime"
            placeholder="选择开场时间"
            format="YYYY-MM-DD HH:mm"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="票价(元)" required>
          <el-input-number v-model="form.price" :min="1" :max="999" :step="5" :precision="2" />
        </el-form-item>
        <el-form-item label="放映版本">
          <el-select v-model="form.version" style="width: 100%">
            <el-option label="普通" value="普通" />
            <el-option label="IMAX" value="IMAX" />
            <el-option label="3D" value="3D" />
            <el-option label="4DX" value="4DX" />
          </el-select>
        </el-form-item>
        <div class="form-hint">散场时间 = 开场时间 + 片长 + 15 分钟清场间隔，系统会自动检测同一影厅的排片时间冲突。</div>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getAdminSchedules, createSchedule, cancelSchedule, getAdminMovies, getAdminHalls, getAdminVenues } from '../../api/admin'
import { fileUrl } from '../../utils/fileUrl'
import { formatDateTime } from '../../utils/format'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const dateRange = ref([])
const query = reactive({ page: 1, size: 10, status: '', venueId: null })
const dialog = reactive({ visible: false })
const form = reactive({ movieId: null, hallId: null, startTime: '', price: 45, version: '普通' })
const movieOptions = ref([])
const hallOptions = ref([])
const venueOptions = ref([])

function statusClass(st) {
  return { 1: 'tag-green', 0: 'tag-red', 2: 'tag-gray' }[st] || 'tag-gray'
}

function soldPercent(row) {
  if (!row.totalSeats) return 0
  return Math.min(100, Math.round((row.soldSeats / row.totalSeats) * 100))
}

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    if (query.status !== '' && query.status !== null) params.status = query.status
    if (query.venueId !== null && query.venueId !== '') params.venueId = query.venueId
    const res = await getAdminSchedules(params)
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

function onFilterChange() {
  query.page = 1
  load()
}

function onSizeChange() {
  query.page = 1
  load()
}

async function loadOptions() {
  try {
    const [mRes, hRes, vRes] = await Promise.all([
      getAdminMovies({ page: 1, size: 100, sort: 'default' }),
      getAdminHalls(),
      getAdminVenues()
    ])
    movieOptions.value = (mRes.data.records || []).filter((m) => m.status === 1)
    hallOptions.value = (hRes.data || []).filter((h) => h.status === 1)
    venueOptions.value = (vRes.data || []).filter((v) => v.status === 1)
  } catch (e) {
    // ignore
  }
}

async function openAdd() {
  await loadOptions()
  form.movieId = movieOptions.value[0]?.id ?? null
  form.hallId = hallOptions.value[0]?.id ?? null
  form.startTime = ''
  form.price = 45
  form.version = '普通'
  dialog.visible = true
}

async function onSubmit() {
  if (!form.movieId) {
    ElMessage.warning('请选择电影')
    return
  }
  if (!form.hallId) {
    ElMessage.warning('请选择影厅')
    return
  }
  if (!form.startTime) {
    ElMessage.warning('请选择开场时间')
    return
  }
  saving.value = true
  try {
    await createSchedule({
      movieId: form.movieId,
      hallId: form.hallId,
      startTime: form.startTime,
      price: Number(form.price),
      version: form.version
    })
    ElMessage.success('排片成功')
    dialog.visible = false
    load()
  } catch (e) {
    // 冲突等错误已由拦截器提示
  } finally {
    saving.value = false
  }
}

async function onCancel(row) {
  try {
    await ElMessageBox.confirm(
      `确定取消《${row.movieTitle}》${formatDateTime(row.startTime, 16)} 在${row.venueName ? row.venueName + ' · ' : ''}${row.hallName}的排片吗？`,
      '取消排片',
      { confirmButtonText: '确认取消', cancelButtonText: '再想想', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await cancelSchedule(row.id)
    ElMessage.success('排片已取消')
    load()
  } catch (e) {
    // ignore
  }
}

onMounted(() => {
  load()
  loadOptions()
})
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

.date-range {
  width: 280px;
}

.status-select {
  width: 130px;
}

.venue-select {
  width: 170px;
}

.movie-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.movie-thumb {
  width: 36px;
  height: 50px;
  border-radius: 4px;
  object-fit: cover;
  background: #e7f4fc;
  flex-shrink: 0;
}

.movie-name {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-1);
}

.venue-name {
  font-size: 12.5px;
  color: #3d6d8c;
  font-weight: 600;
  margin-bottom: 2px;
}

.hall-name {
  font-size: 13px;
  color: var(--text-1);
}

.hall-type {
  font-size: 11.5px;
  color: var(--text-4);
  margin-top: 1px;
}

.ver-pill {
  padding: 1px 8px;
  border-radius: 4px;
  background: #f2f9fd;
  color: #7a93a5;
  font-size: 12px;
}

.price-text {
  color: var(--brand);
  font-weight: 700;
}

.sold-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.sold-track {
  flex: 1;
  height: 6px;
  border-radius: 3px;
  background: #edf6fc;
  overflow: hidden;
}

.sold-fill {
  height: 100%;
  border-radius: 3px;
  background: var(--brand);
  transition: width 0.3s;
}

.sold-text {
  font-size: 12px;
  color: #7a93a5;
  width: 36px;
  flex-shrink: 0;
  text-align: right;
}

.link-btn {
  border: none;
  background: transparent;
  padding: 2px 4px;
  font-size: 13px;
  cursor: pointer;
}

.link-btn.red {
  color: var(--brand);
}

.link-btn:hover {
  text-decoration: underline;
}

.dash {
  color: #b7ccd9;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.form-hint {
  margin: 0 0 0 82px;
  font-size: 12px;
  line-height: 1.7;
  color: #a4b8c7;
}
</style>
