<template>
  <div class="page-card">
    <div class="toolbar">
      <div>
        <div class="toolbar-title">城市管理</div>
        <div class="toolbar-sub">先在城市管理中新建城市，再到门店管理中选择城市、填写门店地址。</div>
      </div>
      <el-button type="primary" :icon="Plus" @click="openAdd">新增城市</el-button>
    </div>

    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="code" label="城市编码" min-width="160" />
      <el-table-column prop="name" label="城市名称" min-width="140" />
      <el-table-column prop="initial" label="首字母" width="90" align="center" />
      <el-table-column prop="sort" label="排序" width="90" align="center" />
      <el-table-column label="操作" width="180">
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

    <el-dialog v-model="dialog.visible" :title="dialog.mode === 'add' ? '新增城市' : '编辑城市'" width="460px" :close-on-click-modal="false">
      <el-form label-width="90px">
        <el-form-item label="城市编码" required>
          <el-input v-model="form.code" maxlength="40" placeholder="如 zhengzhou（小写字母/数字/下划线）" />
        </el-form-item>
        <el-form-item label="城市名称" required>
          <el-input v-model="form.name" maxlength="40" placeholder="如 郑州" />
        </el-form-item>
        <el-form-item label="首字母" required>
          <el-input v-model="form.initial" maxlength="1" placeholder="如 Z" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="999" controls-position="right" style="width: 100%" />
        </el-form-item>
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
import { Plus, Edit, Delete } from '@element-plus/icons-vue'
import { getCities, createCity, updateCity, deleteCity } from '../../api/admin'

const list = ref([])
const loading = ref(false)
const saving = ref(false)
const dialog = reactive({ visible: false, mode: 'add', id: null })
const form = reactive({ code: '', name: '', initial: '', sort: 1 })

async function load() {
  loading.value = true
  try {
    const res = await getCities()
    list.value = res.data || []
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

function openAdd() {
  const maxSort = list.value.reduce((m, c) => Math.max(m, Number(c.sort) || 0), 0)
  form.code = ''
  form.name = ''
  form.initial = ''
  form.sort = maxSort + 1
  dialog.mode = 'add'
  dialog.id = null
  dialog.visible = true
}

function openEdit(row) {
  form.code = row.code
  form.name = row.name
  form.initial = row.initial
  form.sort = Number(row.sort) || 0
  dialog.mode = 'edit'
  dialog.id = row.id
  dialog.visible = true
}

async function onSubmit() {
  if (!form.code.trim()) return ElMessage.warning('请输入城市编码')
  if (!/^[a-z0-9_-]{2,40}$/.test(form.code.trim().toLowerCase())) {
    return ElMessage.warning('城市编码需为 2-40 位小写字母、数字、下划线或短横线')
  }
  if (!form.name.trim()) return ElMessage.warning('请输入城市名称')
  if (!/^[A-Za-z]$/.test(form.initial.trim())) return ElMessage.warning('首字母需为 1 个英文字母')
  saving.value = true
  try {
    const payload = {
      id: dialog.mode === 'edit' ? dialog.id : undefined,
      code: form.code.trim().toLowerCase(),
      name: form.name.trim(),
      initial: form.initial.trim().toUpperCase(),
      sort: Number(form.sort)
    }
    if (dialog.mode === 'add') {
      await createCity(payload)
      ElMessage.success('新增成功')
    } else {
      await updateCity(payload)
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
    await ElMessageBox.confirm(`确定删除城市“${row.name}”吗？该城市下存在门店时不能删除。`, '删除城市', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteCity(row.id)
    ElMessage.success('删除成功')
    load()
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
  padding: 18px 20px 18px;
  box-shadow: 0 1px 4px rgba(20, 24, 40, 0.04);
}
.toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}
.toolbar-title {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink);
}
.toolbar-sub {
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-3);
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
.link-btn .el-icon { font-size: 13px; }
.link-btn.blue { color: #5aa8d6; }
.link-btn.red { color: var(--brand); margin-left: 10px; }
.link-btn:hover { text-decoration: underline; }
</style>
