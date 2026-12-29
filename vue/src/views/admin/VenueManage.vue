<template>
  <div class="venue-page">
    <!-- 地区概览 -->
    <div class="region-bar">
      <div class="region-bar-head">
        <div>
          <div class="region-title">地区概览</div>
          <div class="region-sub">门店数据实时驱动前台城市与地址选择</div>
        </div>
        <el-button size="small" :icon="Refresh" @click="loadAll">刷新</el-button>
      </div>
      <div class="region-stats">
        <div class="rs-item">
          <span class="rs-num">{{ regionSummary.cities }}</span>
          <span class="rs-label">城市</span>
        </div>
        <div class="rs-item">
          <span class="rs-num">{{ regionSummary.venues }}</span>
          <span class="rs-label">门店</span>
        </div>
        <div class="rs-item">
          <span class="rs-num">{{ regionSummary.active }}</span>
          <span class="rs-label">营业中</span>
        </div>
      </div>
      <div class="city-chips">
        <button
          type="button"
          class="city-chip"
          :class="{ active: !cityFilter }"
          @click="cityFilter = ''"
        >全部</button>
        <button
          v-for="c in cities"
          :key="c.code"
          type="button"
          class="city-chip"
          :class="{ active: cityFilter === c.code }"
          @click="cityFilter = c.code"
        >{{ c.name }}</button>
      </div>
    </div>

    <!-- 门店列表 -->
    <div class="page-card">
      <div class="toolbar">
        <div class="toolbar-title">门店管理</div>
        <div class="toolbar-actions">
          <el-input v-model="keyword" size="default" placeholder="搜索门店 / 地址" :prefix-icon="Search" clearable style="width: 220px" />
          <el-button type="primary" :icon="Plus" @click="openAdd">新增门店</el-button>
        </div>
      </div>

      <el-table :data="filteredList" v-loading="loading" style="width: 100%">
        <el-table-column label="门店名称" min-width="180">
          <template #default="{ row }">
            <div class="venue-name">{{ row.name }}</div>
            <div class="venue-addr">{{ row.cityName }} · {{ row.district }}{{ row.businessArea ? ' · ' + row.businessArea : '' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="详细地址" min-width="200">
          <template #default="{ row }">
            <div class="addr-cell">{{ row.address || '—' }}</div>
            <div v-if="row.subway" class="venue-addr">{{ row.subway }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="phone" label="联系电话" width="150" />
        <el-table-column label="影厅" width="90" align="center">
          <template #default="{ row }"><span class="hall-count">{{ row.hallCount }}</span></template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="70" align="center" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 'tag-green' : 'tag-gray'">{{ row.status === 1 ? '营业中' : '已停业' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <button type="button" class="link-btn blue" @click="openEdit(row)">编辑</button>
            <button type="button" class="link-btn" @click="onToggle(row)">{{ row.status === 1 ? '停用' : '启用' }}</button>
            <button type="button" class="link-btn red" @click="onDelete(row)">删除</button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="640px" :close-on-click-modal="false" destroy-on-close>
      <el-form label-width="86px" class="venue-form">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="门店名称" required>
              <el-input v-model="form.name" maxlength="40" placeholder="如：光屿二七广场店" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="城市" required>
              <el-select v-model="form.cityCode" filterable placeholder="选择城市（先在「城市管理」新建）" style="width: 100%" @change="onCityChange">
                <el-option v-for="c in cities" :key="c.code" :label="c.name" :value="c.code" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :span="8">
            <el-form-item label="城市名称" required>
              <el-input v-model="form.cityName" disabled placeholder="选择城市后自动带出" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="首字母">
              <el-input v-model="form.cityInitial" disabled placeholder="自动带出" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="排序">
              <el-input-number v-model="form.sort" :min="0" :max="999" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="行政区" required>
              <el-input v-model="form.district" maxlength="20" placeholder="如：金水区" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="商圈">
              <el-input v-model="form.businessArea" maxlength="20" placeholder="如：二七广场" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="详细地址" required>
          <el-input v-model="form.address" maxlength="80" placeholder="如：二七区二七路 88 号 光屿广场 4F" />
        </el-form-item>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="交通指引">
              <el-input v-model="form.subway" maxlength="80" placeholder="如：地铁 1 号线二七广场站 D 口" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="联系电话">
              <el-input v-model="form.phone" maxlength="20" placeholder="如：0371-6888 1001" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="营业时间">
              <el-input v-model="form.openHours" maxlength="30" placeholder="如：10:00-24:00" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="设施标签">
              <el-input v-model="form.tags" maxlength="120" placeholder="逗号分隔，如：IMAX 激光,杜比全景声" />
            </el-form-item>
          </el-col>
        </el-row>

        <div v-if="dialog.mode === 'add'" class="init-block">
          <div class="init-head">
            <el-switch v-model="form.initHall" active-text="同时初始化一个影厅" />
            <span class="init-tip">开启后将自动生成影厅与座位，前台立即可选座</span>
          </div>
          <div v-if="form.initHall" class="init-hall-cfg">
            <span>影厅规模：</span>
            <el-input-number v-model="form.hallRows" :min="1" :max="26" size="small" controls-position="right" style="width: 110px" /> 行 ×
            <el-input-number v-model="form.hallCols" :min="1" :max="30" size="small" controls-position="right" style="width: 110px" /> 列
            <span class="init-seat-num">共 {{ form.hallRows * form.hallCols }} 座</span>
          </div>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSubmit">{{ dialog.mode === 'add' ? '创建门店' : '保存修改' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh } from '@element-plus/icons-vue'
import {
  getAdminVenues, getAdminCities,
  createVenue, updateVenue, toggleVenueStatus, deleteVenue
} from '../../api/admin'

const list = ref([])
const cities = ref([])
const cityFilter = ref('')
const keyword = ref('')
const loading = ref(false)
const saving = ref(false)
const dialog = reactive({ visible: false, title: '', mode: 'add' })

const emptyForm = () => ({
  id: null, name: '', cityCode: '', cityName: '', cityInitial: '',
  district: '', businessArea: '', address: '', subway: '', phone: '',
  openHours: '', tags: '', sort: 0, status: 1,
  initHall: true, hallRows: 8, hallCols: 10
})
const form = reactive(emptyForm())

const regionSummary = computed(() => {
  const active = list.value.filter((v) => v.status === 1).length
  return {
    cities: new Set(list.value.map((v) => v.cityCode)).size,
    venues: list.value.length,
    active
  }
})

const filteredList = computed(() => {
  const city = cityFilter.value
  const kw = keyword.value.trim().toLowerCase()
  return list.value.filter((v) => {
    if (city && v.cityCode !== city) return false
    if (!kw) return true
    return [v.name, v.address, v.district, v.businessArea, v.cityName]
      .some((s) => (s || '').toLowerCase().includes(kw))
  })
})

async function load() {
  loading.value = true
  try {
    // 一次取全量门店，城市筛选在前端完成，保证顶部统计始终是全量口径
    const res = await getAdminVenues()
    list.value = res.data || []
  } catch (e) { /* ignore */ } finally {
    loading.value = false
  }
}

async function loadMeta() {
  try {
    const c = await getAdminCities()
    cities.value = c.data || []
  } catch (e) { /* ignore */ }
}

function loadAll() { load(); loadMeta() }

function onCityChange(code) {
  const city = cities.value.find((c) => c.code === code)
  if (city) {
    form.cityName = city.name
    form.cityInitial = city.initial
  } else {
    form.cityName = ''
    form.cityInitial = ''
  }
}

function openAdd() {
  Object.assign(form, emptyForm())
  form.cityCode = cities.value[0]?.code || ''
  onCityChange(form.cityCode)
  dialog.title = '新增门店'
  dialog.mode = 'add'
  dialog.visible = true
}

function openEdit(row) {
  Object.assign(form, emptyForm(), row, { initHall: false })
  dialog.title = '编辑门店'
  dialog.mode = 'edit'
  dialog.visible = true
}

async function onSubmit() {
  if (!form.name || !form.name.trim()) return ElMessage.warning('请输入门店名称')
  if (!form.cityCode || !form.cityCode.trim()) {
    return ElMessage.warning('请先在「城市管理」中新增城市，再回来选择城市')
  }
  if (!form.district || !form.district.trim()) return ElMessage.warning('请输入行政区')
  if (!form.address || !form.address.trim()) return ElMessage.warning('请输入详细地址')
  saving.value = true
  try {
    const payload = { ...form }
    delete payload.hallCount
    if (dialog.mode === 'add') {
      await createVenue(payload)
      ElMessage.success('门店创建成功')
    } else {
      await updateVenue(payload)
      ElMessage.success('修改成功')
    }
    dialog.visible = false
    loadAll()
  } catch (e) { /* ignore */ } finally {
    saving.value = false
  }
}

async function onToggle(row) {
  try {
    await toggleVenueStatus(row.id)
    ElMessage.success(row.status === 1 ? '已停用' : '已启用')
    loadAll()
  } catch (e) { /* ignore */ }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.name}」吗？该操作不可恢复。`, '提示', { type: 'warning' })
    await deleteVenue(row.id)
    ElMessage.success('删除成功')
    loadAll()
  } catch (e) { /* 用户取消或失败 */ }
}

onMounted(loadAll)
</script>

<style scoped>
.venue-page { display: flex; flex-direction: column; gap: 16px; }
.region-bar {
  background: linear-gradient(135deg, #eaf7ff 0%, #f7fbff 60%, #fff8ec 100%);
  border: 1px solid #dbeefb; border-radius: 18px; padding: 18px 22px;
}
.region-bar-head { display: flex; align-items: flex-start; justify-content: space-between; }
.region-title { font-family: var(--font-serif); font-size: 17px; font-weight: 700; color: var(--ink); }
.region-sub { font-size: 12px; color: var(--text-3); margin-top: 3px; }
.region-stats { display: flex; gap: 30px; margin: 16px 0 12px; }
.rs-item { display: flex; align-items: baseline; gap: 6px; }
.rs-num { font-size: 26px; font-weight: 700; color: var(--brand-dark); font-family: var(--font-serif); }
.rs-label { font-size: 12px; color: var(--text-3); }
.city-chips { display: flex; flex-wrap: wrap; gap: 7px; }
.city-chip {
  border: 1px solid #d6e9f6; background: rgba(255,255,255,.8); color: var(--text-2);
  border-radius: 999px; padding: 5px 14px; font-size: 12px; cursor: pointer; transition: all .18s;
}
.city-chip:hover { border-color: #8bcdf0; color: var(--brand-dark); }
.city-chip.active { background: var(--brand-dark); color: #fff; border-color: var(--brand-dark); }
.page-card { background: #fff; border: 1px solid #eaf1f6; border-radius: 18px; padding: 18px 20px; }
.toolbar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; flex-wrap: wrap; gap: 12px; }
.toolbar-title { font-size: 16px; font-weight: 700; color: var(--ink); }
.toolbar-actions { display: flex; gap: 10px; align-items: center; }
.venue-name { font-weight: 600; color: var(--ink); }
.venue-addr { font-size: 11.5px; color: var(--text-3); margin-top: 3px; }
.addr-cell { color: var(--text-2); font-size: 13px; }
.hall-count { display: inline-flex; align-items: center; justify-content: center; min-width: 26px; height: 26px; border-radius: 8px; background: #eaf7ff; color: var(--brand-dark); font-weight: 600; font-size: 12px; }
.tag { display: inline-block; padding: 3px 10px; border-radius: 999px; font-size: 12px; }
.tag-green { background: #e6f7ee; color: #2e9e6b; }
.tag-gray { background: #f0f2f5; color: #98a2ad; }
.link-btn { border: none; background: none; color: var(--text-2); font-size: 12.5px; cursor: pointer; padding: 3px 7px; }
.link-btn:hover { color: var(--brand-dark); }
.link-btn.blue { color: var(--brand-dark); }
.link-btn.red { color: #e05260; }
.venue-form :deep(.el-form-item) { margin-bottom: 14px; }
.init-block { border: 1px dashed #bfe0f5; border-radius: 12px; padding: 14px 16px; background: #f6fcff; }
.init-head { display: flex; align-items: center; gap: 14px; flex-wrap: wrap; }
.init-tip { font-size: 12px; color: var(--text-3); }
.init-hall-cfg { margin-top: 12px; display: flex; align-items: center; gap: 8px; font-size: 13px; color: var(--text-2); }
.init-seat-num { color: var(--brand-dark); font-weight: 600; margin-left: 6px; }
</style>
