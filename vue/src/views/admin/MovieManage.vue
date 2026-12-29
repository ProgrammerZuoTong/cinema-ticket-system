<template>
  <div class="page-card">
    <!-- 工具栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <el-input
          v-model="query.keyword"
          class="search-input"
          placeholder="搜索电影名、导演、演员..."
          clearable
          :prefix-icon="Search"
          @keyup.enter="onSearch"
          @clear="onSearch"
        />
        <el-select v-model="query.status" class="status-select" placeholder="全部状态" @change="onSearch">
          <el-option label="全部状态" value="" />
          <el-option label="正在上映" :value="1" />
          <el-option label="即将上映" :value="0" />
        </el-select>
      </div>
      <el-button type="primary" :icon="Plus" @click="openAdd">新增电影</el-button>
    </div>

    <!-- 表格 -->
    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column label="海报" width="76">
        <template #default="{ row }">
          <img class="poster-thumb" :src="fileUrl(row.poster)" :alt="row.title" />
        </template>
      </el-table-column>
      <el-table-column label="电影名" min-width="230">
        <template #default="{ row }">
          <div class="movie-title-cell">{{ row.title }}</div>
          <div class="movie-sub-cell">{{ row.originalTitle || '—' }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="director" label="导演" min-width="120" show-overflow-tooltip />
      <el-table-column label="片长" width="96">
        <template #default="{ row }">{{ row.duration }} 分钟</template>
      </el-table-column>
      <el-table-column label="评分" width="82">
        <template #default="{ row }">
          <span class="score-text">{{ Number(row.score).toFixed(1) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="releaseDate" label="上映日期" width="118" />
      <el-table-column label="状态" width="102">
        <template #default="{ row }">
          <span class="tag" :class="row.status === 1 ? 'tag-green' : 'tag-orange'">
            {{ row.status === 1 ? '正在上映' : '即将上映' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="132" fixed="right">
        <template #default="{ row }">
          <button type="button" class="link-btn blue" @click="openEdit(row)">
            <el-icon><Edit /></el-icon>编辑
          </button>
          <button type="button" class="link-btn red" @click="onDelete(row)">
            <el-icon><Delete /></el-icon>删除
          </button>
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

    <!-- 新增 / 编辑电影 -->
    <el-dialog v-model="dialog.visible" :title="dialog.mode === 'add' ? '新增电影' : '编辑电影'" width="720px" :close-on-click-modal="false">
      <el-form label-width="82px" class="movie-form">
        <div class="form-grid">
          <el-form-item label="电影名称" required>
            <el-input v-model="form.title" maxlength="100" placeholder="请输入电影名称" />
          </el-form-item>
          <el-form-item label="英文名">
            <el-input v-model="form.originalTitle" maxlength="150" placeholder="外文名 / 副标题" />
          </el-form-item>
          <el-form-item label="导演">
            <el-input v-model="form.director" maxlength="100" placeholder="请输入导演" />
          </el-form-item>
          <el-form-item label="主演">
            <el-input v-model="form.actors" maxlength="500" placeholder="多位主演用逗号分隔" />
          </el-form-item>
          <el-form-item label="分类" required>
            <el-select v-model="form.categories" multiple collapse-tags collapse-tags-tooltip placeholder="请选择分类" style="width: 100%">
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.name" />
            </el-select>
          </el-form-item>
          <el-form-item label="片长" required>
            <el-input-number v-model="form.duration" :min="1" :max="400" :step="1" controls-position="right" />
          </el-form-item>
          <el-form-item label="语言">
            <el-input v-model="form.language" maxlength="50" placeholder="如：汉语普通话" />
          </el-form-item>
          <el-form-item label="地区">
            <el-input v-model="form.region" maxlength="50" placeholder="如：中国大陆" />
          </el-form-item>
          <el-form-item label="上映日期" required>
            <el-date-picker v-model="form.releaseDate" type="date" value-format="YYYY-MM-DD" placeholder="选择上映日期" style="width: 100%" />
          </el-form-item>
          <el-form-item label="评分">
            <el-input-number v-model="form.score" :min="0" :max="10" :step="0.1" :precision="1" controls-position="right" />
          </el-form-item>
          <el-form-item label="热度">
            <el-input-number v-model="form.heat" :min="0" :max="999999" :step="100" controls-position="right" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option label="正在上映" :value="1" />
              <el-option label="即将上映" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item label="海报" class="span-2">
            <div class="poster-editor">
              <div class="poster-preview">
                <img v-if="form.poster" :src="fileUrl(form.poster)" alt="海报预览" />
                <span v-else>暂无海报</span>
              </div>
              <div class="poster-actions">
                <el-button :loading="uploading" @click="choosePoster">{{ uploading ? '上传中...' : '上传海报' }}</el-button>
                <span class="poster-tip">建议尺寸 400×660，支持 jpg / png / webp，不超过 5MB</span>
              </div>
              <input ref="posterInput" type="file" accept="image/jpeg,image/png,image/webp,image/gif" class="hidden-file" @change="onPosterChange" />
            </div>
          </el-form-item>
          <el-form-item label="剧情简介" class="span-2">
            <el-input v-model="form.description" type="textarea" :rows="3" maxlength="2000" placeholder="请输入剧情简介" />
          </el-form-item>
        </div>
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
import { Search, Plus, Edit, Delete } from '@element-plus/icons-vue'
import { getAdminMovies, createMovie, updateMovie, deleteMovie, getAdminCategories } from '../../api/admin'
import { uploadFile } from '../../api/portal'
import { fileUrl } from '../../utils/fileUrl'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const categories = ref([])
const saving = ref(false)
const uploading = ref(false)
const posterInput = ref(null)

const query = reactive({ page: 1, size: 10, keyword: '', status: '', sort: 'default' })
const dialog = reactive({ visible: false, mode: 'add', id: null })

const form = reactive({
  title: '',
  originalTitle: '',
  director: '',
  actors: '',
  categories: [],
  duration: 120,
  language: '汉语普通话',
  region: '中国大陆',
  releaseDate: '',
  score: 8.0,
  heat: 1000,
  poster: '',
  description: '',
  status: 1
})

function resetForm() {
  Object.assign(form, {
    title: '',
    originalTitle: '',
    director: '',
    actors: '',
    categories: [],
    duration: 120,
    language: '汉语普通话',
    region: '中国大陆',
    releaseDate: '',
    score: 8.0,
    heat: 1000,
    poster: '',
    description: '',
    status: 1
  })
}

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size, sort: 'default' }
    if (query.keyword.trim()) params.keyword = query.keyword.trim()
    if (query.status !== '' && query.status !== null) params.status = query.status
    const res = await getAdminMovies(params)
    list.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

async function loadCategories() {
  try {
    const res = await getAdminCategories()
    categories.value = res.data || []
  } catch (e) {
    // ignore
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

function openAdd() {
  resetForm()
  dialog.mode = 'add'
  dialog.id = null
  dialog.visible = true
}

function openEdit(row) {
  resetForm()
  dialog.mode = 'edit'
  dialog.id = row.id
  Object.assign(form, {
    title: row.title || '',
    originalTitle: row.originalTitle || '',
    director: row.director || '',
    actors: row.actors || '',
    categories: (row.category || '').split(',').filter(Boolean),
    duration: Number(row.duration) || 120,
    language: row.language || '',
    region: row.region || '',
    releaseDate: row.releaseDate || '',
    score: Number(row.score) || 0,
    heat: Number(row.heat) || 0,
    poster: row.poster || '',
    description: row.description || '',
    status: row.status
  })
  dialog.visible = true
}

function choosePoster() {
  if (uploading.value) return
  posterInput.value && posterInput.value.click()
}

async function onPosterChange(e) {
  const file = e.target.files && e.target.files[0]
  e.target.value = ''
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片大小不能超过 5MB')
    return
  }
  uploading.value = true
  try {
    const res = await uploadFile(file)
    form.poster = res.data.url
    ElMessage.success('海报上传成功')
  } catch (err) {
    // ignore
  } finally {
    uploading.value = false
  }
}

async function onSubmit() {
  if (!form.title.trim()) {
    ElMessage.warning('请输入电影名称')
    return
  }
  if (!form.categories.length) {
    ElMessage.warning('请至少选择一个电影分类')
    return
  }
  if (!form.releaseDate) {
    ElMessage.warning('请选择上映日期')
    return
  }
  if (!form.duration || form.duration < 1) {
    ElMessage.warning('请输入正确的片长')
    return
  }
  const payload = {
    title: form.title.trim(),
    originalTitle: form.originalTitle.trim(),
    director: form.director.trim(),
    actors: form.actors.trim(),
    categories: form.categories,
    duration: Number(form.duration),
    language: form.language.trim(),
    region: form.region.trim(),
    releaseDate: form.releaseDate,
    score: Number(form.score),
    heat: Number(form.heat),
    poster: form.poster,
    description: form.description,
    status: form.status
  }
  saving.value = true
  try {
    if (dialog.mode === 'add') {
      await createMovie(payload)
      ElMessage.success('新增成功')
    } else {
      await updateMovie(dialog.id, payload)
      ElMessage.success('修改成功')
    }
    dialog.visible = false
    load()
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除电影《${row.title}》吗？删除后前台将不再展示。`, '删除电影', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteMovie(row.id)
    ElMessage.success('删除成功')
    if (list.value.length === 1 && query.page > 1) query.page -= 1
    load()
  } catch (e) {
    // ignore
  }
}

onMounted(() => {
  loadCategories()
  load()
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

.search-input {
  width: 240px;
}

.status-select {
  width: 130px;
}

.poster-thumb {
  width: 44px;
  height: 62px;
  border-radius: 4px;
  object-fit: cover;
  background: #e7f4fc;
}

.movie-title-cell {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-1);
}

.movie-sub-cell {
  font-size: 12px;
  color: var(--text-4);
  margin-top: 2px;
}

.score-text {
  font-weight: 700;
  color: #d99a3f;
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
  margin-left: 8px;
}

.link-btn:hover {
  text-decoration: underline;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.movie-form {
  padding: 4px 4px 0;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  column-gap: 18px;
}

.form-grid .span-2 {
  grid-column: span 2;
}

.poster-editor {
  display: flex;
  align-items: flex-end;
  gap: 14px;
}

.poster-preview {
  width: 78px;
  height: 110px;
  border-radius: 6px;
  overflow: hidden;
  background: #f4f9fd;
  border: 1px dashed #d9ebf6;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #a4b8c7;
  flex-shrink: 0;
}

.poster-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.poster-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  padding-bottom: 4px;
}

.poster-tip {
  font-size: 12px;
  color: #a4b8c7;
}

.hidden-file {
  display: none;
}
</style>
