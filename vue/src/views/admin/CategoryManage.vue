<template>
  <div class="page-card">
    <div class="toolbar">
      <el-button type="primary" :icon="Plus" @click="openAdd">新增分类</el-button>
    </div>

    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column prop="id" label="ID" width="90" />
      <el-table-column prop="name" label="分类名称" min-width="260" />
      <el-table-column prop="sort" label="排序" width="140" />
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

    <el-dialog v-model="dialog.visible" :title="dialog.mode === 'add' ? '新增分类' : '编辑分类'" width="440px" :close-on-click-modal="false">
      <el-form label-width="82px">
        <el-form-item label="分类名称" required>
          <el-input v-model="form.name" maxlength="20" placeholder="请输入分类名称" @keyup.enter="onSubmit" />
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
import { getAdminCategories, createCategory, updateCategory, deleteCategory } from '../../api/admin'

const list = ref([])
const loading = ref(false)
const saving = ref(false)
const dialog = reactive({ visible: false, mode: 'add', id: null })
const form = reactive({ name: '', sort: 1 })

async function load() {
  loading.value = true
  try {
    const res = await getAdminCategories()
    list.value = res.data || []
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

function openAdd() {
  const maxSort = list.value.reduce((m, c) => Math.max(m, Number(c.sort) || 0), 0)
  form.name = ''
  form.sort = maxSort + 1
  dialog.mode = 'add'
  dialog.id = null
  dialog.visible = true
}

function openEdit(row) {
  form.name = row.name
  form.sort = Number(row.sort) || 0
  dialog.mode = 'edit'
  dialog.id = row.id
  dialog.visible = true
}

async function onSubmit() {
  if (!form.name.trim()) {
    ElMessage.warning('请输入分类名称')
    return
  }
  saving.value = true
  try {
    const payload = { name: form.name.trim(), sort: Number(form.sort) }
    if (dialog.mode === 'add') {
      await createCategory(payload)
      ElMessage.success('新增成功')
    } else {
      await updateCategory(dialog.id, payload)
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
    await ElMessageBox.confirm(`确定删除分类“${row.name}”吗？`, '删除分类', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  try {
    await deleteCategory(row.id)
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
</style>
