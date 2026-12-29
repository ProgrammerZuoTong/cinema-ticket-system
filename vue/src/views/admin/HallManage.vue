<template>
  <div class="page-card">
    <div class="toolbar">
      <el-select v-model="venueFilter" placeholder="全部门店" clearable filterable style="width: 240px" @change="load">
        <el-option v-for="v in venues" :key="v.id" :label="`${v.cityName} · ${v.name}`" :value="v.id" />
      </el-select>
      <el-button type="primary" :icon="Plus" @click="openAdd">新增影厅</el-button>
    </div>

    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column label="所属门店" min-width="160">
        <template #default="{ row }">
          <span class="venue-cell">{{ row.venueName || '光屿中心店' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="name" label="影厅名称" min-width="140" />
      <el-table-column prop="type" label="类型" width="140" />
      <el-table-column prop="rowCount" label="行数" width="120" />
      <el-table-column prop="colCount" label="列数" width="120" />
      <el-table-column label="有效座位" width="140">
        <template #default="{ row }">{{ row.validSeats }} 座</template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <span class="tag" :class="row.status === 1 ? 'tag-green' : 'tag-gray'">{{ row.status === 1 ? '正常' : '停用' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="190">
        <template #default="{ row }">
          <button type="button" class="link-btn blue" @click="goSeats(row)">
            <el-icon><Setting /></el-icon>座位配置
          </button>
          <button type="button" class="link-btn red" @click="onDelete(row)">
            <el-icon><Delete /></el-icon>删除
          </button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog.visible" title="新增影厅" width="480px" :close-on-click-modal="false">
      <el-form label-width="82px">
        <el-form-item label="所属门店" required>
          <el-select v-model="form.venueId" style="width: 100%" @change="syncHallName">
            <el-option
              v-for="v in activeVenues"
              :key="v.id"
              :label="`${v.cityName} · ${v.name}（${v.district}）`"
              :value="v.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="影厅名称" required>
          <el-input v-model="form.name" maxlength="30" placeholder="如：4号厅" />
        </el-form-item>
        <el-form-item label="影厅类型" required>
          <el-select v-model="form.type" style="width: 100%">
            <el-option label="IMAX" value="IMAX" />
            <el-option label="4DX" value="4DX" />
            <el-option label="普通厅" value="普通厅" />
            <el-option label="杜比全景声" value="杜比全景声" />
            <el-option label="VIP厅" value="VIP厅" />
          </el-select>
        </el-form-item>
        <el-form-item label="行数" required>
          <el-input-number v-model="form.rowCount" :min="1" :max="26" controls-position="right" style="width: 100%" />
        </el-form-item>
        <el-form-item label="列数" required>
          <el-input-number v-model="form.colCount" :min="1" :max="30" controls-position="right" style="width: 100%" />
        </el-form-item>
        <div class="form-hint">创建后将自动生成 {{ form.rowCount }} 行 × {{ form.colCount }} 列，共 {{ form.rowCount * form.colCount }} 个座位（默认普通座），可在“座位配置”中调整类型。</div>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="onSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Setting, Delete } from '@element-plus/icons-vue'
import { getAdminHalls, createHall, deleteHall, getAdminVenues } from '../../api/admin'

const router = useRouter()
const list = ref([])
const allHalls = ref([])
const venues = ref([])
const venueFilter = ref(null)
const loading = ref(false)
const saving = ref(false)
const dialog = reactive({ visible: false })
const form = reactive({ venueId: null, name: '', type: '普通厅', rowCount: 8, colCount: 10 })
const activeVenues = computed(() => venues.value.filter((v) => v.status === 1))

async function load() {
  loading.value = true
  try {
    const res = await getAdminHalls(venueFilter.value || undefined)
    list.value = res.data || []
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

async function loadVenues() {
  try {
    const res = await getAdminVenues()
    venues.value = res.data || []
  } catch (e) {
    venues.value = []
  }
}

async function loadAllHalls() {
  try {
    const res = await getAdminHalls()
    allHalls.value = res.data || []
  } catch (e) {
    allHalls.value = []
  }
}

/** 按所选门店已有影厅自动建议下一个编号（如 4号厅） */
function syncHallName() {
  const siblings = allHalls.value.filter((h) => h.venueId === form.venueId)
  let max = 0
  for (const h of siblings) {
    const m = String(h.name || '').match(/^(\d+)/)
    if (m) max = Math.max(max, Number(m[1]))
  }
  const next = max > 0 ? max + 1 : siblings.length + 1
  const name = `${next}号厅`
  if (!form.name || /^\d+号厅$/.test(form.name) || siblings.some((h) => h.name === form.name)) {
    form.name = name
  }
}

async function openAdd() {
  if (!venues.value.length) await loadVenues()
  await loadAllHalls()
  form.venueId = activeVenues.value[0]?.id || null
  form.name = ''
  form.type = '普通厅'
  form.rowCount = 8
  form.colCount = 10
  syncHallName()
  dialog.visible = true
}

function goSeats(row) {
  router.push(`/admin/halls/${row.id}/seats`)
}

async function onSubmit() {
  if (!form.venueId) {
    ElMessage.warning('请选择所属门店（如无营业中门店，请先到门店管理新增或启用）')
    return
  }
  if (!form.name.trim()) {
    ElMessage.warning('请输入影厅名称')
    return
  }
  saving.value = true
  try {
    await createHall({
      venueId: form.venueId,
      name: form.name.trim(),
      type: form.type,
      rowCount: Number(form.rowCount),
      colCount: Number(form.colCount)
    })
    ElMessage.success('新增成功')
    dialog.visible = false
    load()
    loadAllHalls()
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除影厅“${row.name}”吗？删除后其座位模板将一并移除。`, '删除影厅', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteHall(row.id)
    ElMessage.success('删除成功')
    load()
    loadAllHalls()
  } catch (e) {
    // ignore
  }
}

onMounted(() => {
  load()
  loadVenues()
  loadAllHalls()
})
</script>

<style scoped>
.venue-cell {
  font-size: 13px;
  color: #243d50;
  font-weight: 500;
}

.page-card {
  background: #fff;
  border-radius: 12px;
  padding: 18px 20px 18px;
  box-shadow: 0 1px 4px rgba(20, 24, 40, 0.04);
}

.toolbar {
  margin-bottom: 16px;
}

.link-btn {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  border: none;
  background: transparent;
  padding: 2px 4px;
  font-size: 13px;
  cursor: pointer;
}

.link-btn .el-icon {
  font-size: 13px;
}

.link-btn.blue {
  color: #5aa8d6;
}

.link-btn.red {
  color: var(--brand);
  margin-left: 10px;
}

.link-btn:hover {
  text-decoration: underline;
}

.form-hint {
  margin: 2px 0 0 82px;
  font-size: 12px;
  line-height: 1.6;
  color: #a4b8c7;
}
</style>
