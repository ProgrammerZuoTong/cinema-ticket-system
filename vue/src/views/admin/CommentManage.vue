<template>
  <div class="page-card">
    <div class="toolbar">
      <div class="toolbar-title">评价管理</div>
      <div class="toolbar-actions">
        <span class="cfg-label">每人每片最多评价</span>
        <el-input-number v-model="commentMax" :min="1" :max="10" size="small" style="width: 110px" />
        <el-button size="small" :loading="savingCfg" @click="saveConfig">保存规则</el-button>
        <el-select v-model="query.status" clearable placeholder="全部状态" style="width: 130px" @change="search">
          <el-option label="显示中" :value="1" />
          <el-option label="已隐藏" :value="0" />
        </el-select>
        <el-button type="primary" @click="search">查询</el-button>
      </div>
    </div>

    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column label="用户" min-width="130">
        <template #default="{ row }">{{ row.nickname || '匿名影迷' }}</template>
      </el-table-column>
      <el-table-column prop="movieTitle" label="影片" min-width="140" />
      <el-table-column label="评分" width="90">
        <template #default="{ row }">{{ Number(row.rating).toFixed(1) }}</template>
      </el-table-column>
      <el-table-column prop="content" label="内容" min-width="260" show-overflow-tooltip />
      <el-table-column label="来源" width="100">
        <template #default="{ row }">
          <span class="tag" :class="row.purchased ? 'tag-green' : 'tag-blue'">{{ row.purchased ? '购票观影' : '看过' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <span class="tag" :class="row.status === 1 ? 'tag-green' : 'tag-gray'">{{ row.status === 1 ? '显示中' : '已隐藏' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="时间" width="150">
        <template #default="{ row }">{{ formatDateTime(row.createTime, 16) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <button type="button" class="link-btn blue" @click="openEdit(row)">编辑</button>
          <button type="button" class="link-btn" @click="toggle(row)">{{ row.status === 1 ? '隐藏' : '显示' }}</button>
          <button type="button" class="link-btn red" @click="onDelete(row)">删除</button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination v-model:current-page="query.page" background layout="total, prev, pager, next" :total="total" :page-size="query.size" @current-change="load" />
    </div>

    <el-dialog v-model="dialog.visible" title="编辑评价" width="520px" :close-on-click-modal="false">
      <el-form label-width="70px">
        <el-form-item label="评分">
          <el-input-number v-model="dialog.rating" :min="0.5" :max="10" :step="0.5" :precision="1" style="width: 160px" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="dialog.content" type="textarea" :rows="5" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="dialog.status" :active-value="1" :inactive-value="0" active-text="显示" inactive-text="隐藏" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminComments, getCommentConfig, updateCommentConfig, updateCommentStatus, updateComment, deleteComment } from '../../api/admin'
import { formatDateTime } from '../../utils/format'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const savingCfg = ref(false)
const commentMax = ref(3)
const query = reactive({ page: 1, size: 10, status: '' })
const dialog = reactive({ visible: false, id: null, rating: 10, content: '', status: 1 })

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.status !== '' && query.status !== null) params.status = query.status
    const res = await getAdminComments(params)
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

async function loadConfig() {
  try {
    const res = await getCommentConfig()
    commentMax.value = Number(res.data?.maxPerMovie || 3)
  } catch (e) {
    // ignore
  }
}

async function saveConfig() {
  savingCfg.value = true
  try {
    const res = await updateCommentConfig(Number(commentMax.value))
    commentMax.value = Number(res.data?.maxPerMovie || commentMax.value)
    ElMessage.success('评价规则已保存')
  } catch (e) {
    // ignore
  } finally {
    savingCfg.value = false
  }
}

function search() {
  query.page = 1
  load()
}

function openEdit(row) {
  dialog.id = row.id
  dialog.rating = Number(row.rating)
  dialog.content = row.content
  dialog.status = row.status
  dialog.visible = true
}

async function save() {
  if (!dialog.content.trim()) return ElMessage.warning('评论内容不能为空')
  saving.value = true
  try {
    await updateComment(dialog.id, { rating: dialog.rating, content: dialog.content.trim(), status: dialog.status })
    ElMessage.success('保存成功')
    dialog.visible = false
    load()
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  try {
    await updateCommentStatus(row.id, row.status === 1 ? 0 : 1)
    ElMessage.success(row.status === 1 ? '已隐藏' : '已显示')
    load()
  } catch (e) {
    // ignore
  }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm('确定删除这条评价吗？删除后前台不再展示。', '删除评价', { type: 'warning' })
  } catch (e) {
    return
  }
  try {
    await deleteComment(row.id)
    ElMessage.success('删除成功')
    load()
  } catch (e) {
    // ignore
  }
}

onMounted(() => {
  load()
  loadConfig()
})
</script>

<style scoped>
.page-card { background: #fff; border-radius: 12px; padding: 18px 20px; box-shadow: 0 1px 4px rgba(20, 24, 40, 0.04); }
.toolbar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; gap: 12px; flex-wrap: wrap; }
.toolbar-title { font-size: 16px; font-weight: 700; color: var(--ink); }
.toolbar-actions { display: flex; gap: 10px; align-items: center; }
.cfg-label { font-size: 12.5px; color: var(--text-3); }
.tag { display: inline-block; padding: 3px 10px; border-radius: 999px; font-size: 12px; }
.tag-green { background: #e6f7ee; color: #2e9e6b; }
.tag-blue { background: #eaf7ff; color: #3c7eab; }
.tag-gray { background: #f0f2f5; color: #98a2ad; }
.link-btn { border: none; background: none; color: var(--text-2); font-size: 12.5px; cursor: pointer; padding: 3px 6px; }
.link-btn.blue { color: #5aa8d6; }
.link-btn.red { color: #e05260; }
.link-btn:hover { text-decoration: underline; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
</style>
