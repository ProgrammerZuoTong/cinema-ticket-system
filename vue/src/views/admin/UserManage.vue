<template>
  <div class="page-card">
    <!-- 筛选栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <el-input
          v-model="query.keyword"
          class="search-input"
          placeholder="搜索用户名"
          clearable
          :prefix-icon="Search"
          @keyup.enter="onSearch"
          @clear="onSearch"
        />
        <el-button type="primary" @click="onSearch">查询</el-button>
      </div>
    </div>

    <!-- 表格 -->
    <el-table :data="list" v-loading="loading" style="width: 100%">
      <el-table-column prop="id" label="ID" width="64" />
      <el-table-column label="用户" min-width="200">
        <template #default="{ row }">
          <div class="user-cell">
            <img class="user-avatar" :src="fileUrl(row.avatar)" @error="onAvatarError" alt="头像" />
            <div class="user-text">
              <div class="user-nick">{{ row.nickname || '—' }}</div>
              <div class="user-account">@{{ row.username }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="phone" label="手机号" width="132">
        <template #default="{ row }">{{ row.phone || '—' }}</template>
      </el-table-column>
      <el-table-column prop="email" label="邮箱" min-width="190" show-overflow-tooltip>
        <template #default="{ row }">{{ row.email || '—' }}</template>
      </el-table-column>
      <el-table-column label="角色" width="92">
        <template #default="{ row }">
          <span class="tag" :class="row.role === 'ADMIN' ? 'tag-red' : 'tag-blue'">{{ row.role === 'ADMIN' ? '管理员' : '用户' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="88">
        <template #default="{ row }">
          <span class="tag" :class="row.status === 1 ? 'tag-green' : 'tag-red'">{{ row.status === 1 ? '正常' : '禁用' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="158">
        <template #default="{ row }">{{ formatDateTime(row.createTime, 16) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <button v-if="!isSelf(row)" type="button" class="link-btn blue" @click="openEdit(row)">
            <el-icon><Edit /></el-icon>编辑
          </button>
          <template v-if="!isSelf(row) && row.role !== 'ADMIN'">
            <button v-if="row.status === 1" type="button" class="link-btn red" @click="onToggle(row)">禁用</button>
            <button v-else type="button" class="link-btn green" @click="onToggle(row)">启用</button>
          </template>
          <span v-if="isSelf(row)" class="dash">当前账号</span>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="edit.visible" title="编辑用户" width="500px" :close-on-click-modal="false">
      <el-form label-width="90px" class="edit-form">
        <el-form-item label="用户名" required>
          <el-input v-model="edit.username" maxlength="20" placeholder="3-20 位字母、数字或下划线" />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="edit.nickname" maxlength="20" placeholder="不超过 20 个字符" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="edit.phone" maxlength="11" placeholder="选填" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="edit.email" maxlength="60" placeholder="选填" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="edit.role" style="width: 100%">
            <el-option label="普通用户" value="USER" />
            <el-option label="管理员" value="ADMIN" />
          </el-select>
        </el-form-item>
        <el-form-item label="新密码">
          <el-input v-model="edit.password" type="password" show-password maxlength="20" placeholder="留空表示不修改，6-20 位" />
        </el-form-item>
        <div class="edit-tip">管理员可修改其他用户的账号、角色和密码；自己的账号请在“个人设置”中修改。</div>
      </el-form>
      <template #footer>
        <el-button @click="edit.visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>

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
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit, Search } from '@element-plus/icons-vue'
import { getAdminUsers, updateUserStatus, updateAdminUser } from '../../api/admin'
import { fileUrl, DEFAULT_AVATAR } from '../../utils/fileUrl'
import { formatDateTime } from '../../utils/format'
import { useUserStore } from '../../stores/useUserStore'

const store = useUserStore()
const list = ref([])
const total = ref(0)
const loading = ref(false)
const saving = ref(false)
const query = reactive({ page: 1, size: 10, keyword: '' })
const edit = reactive({
  visible: false,
  id: null,
  username: '',
  nickname: '',
  phone: '',
  email: '',
  role: 'USER',
  password: ''
})

function isSelf(row) {
  return row.id === store.user?.id
}

function onAvatarError(e) {
  e.target.src = DEFAULT_AVATAR
}

async function load() {
  loading.value = true
  try {
    const params = { page: query.page, size: query.size }
    if (query.keyword.trim()) params.keyword = query.keyword.trim()
    const res = await getAdminUsers(params)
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

function openEdit(row) {
  edit.id = row.id
  edit.username = row.username || ''
  edit.nickname = row.nickname || ''
  edit.phone = row.phone || ''
  edit.email = row.email || ''
  edit.role = row.role || 'USER'
  edit.password = ''
  edit.visible = true
}

async function saveEdit() {
  if (!edit.username.trim()) return ElMessage.warning('请输入用户名')
  if (!/^[a-zA-Z0-9_]{3,20}$/.test(edit.username.trim())) {
    return ElMessage.warning('用户名需为 3-20 位字母、数字或下划线')
  }
  if (edit.password && (edit.password.length < 6 || edit.password.length > 20)) {
    return ElMessage.warning('新密码需为 6-20 位')
  }
  saving.value = true
  try {
    await updateAdminUser(edit.id, {
      username: edit.username.trim(),
      nickname: edit.nickname.trim(),
      phone: edit.phone.trim(),
      email: edit.email.trim(),
      role: edit.role,
      password: edit.password
    })
    ElMessage.success('保存成功')
    edit.visible = false
    load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

async function onToggle(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await ElMessageBox.confirm(
      next === 0
        ? `确定禁用用户“${row.nickname || row.username}”吗？禁用后该用户将无法登录。`
        : `确定启用用户“${row.nickname || row.username}”吗？`,
      next === 0 ? '禁用用户' : '启用用户',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await updateUserStatus(row.id, next)
    ElMessage.success(next === 1 ? '用户已启用' : '用户已禁用')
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

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  object-fit: cover;
  background: #e7f4fc;
  flex-shrink: 0;
}

.user-text {
  min-width: 0;
}

.user-nick {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-1);
  line-height: 1.3;
}

.user-account {
  font-size: 12px;
  color: var(--text-4);
  line-height: 1.4;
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

.link-btn.green {
  color: #34967d;
}

.link-btn:hover {
  text-decoration: underline;
}

.dash {
  color: #b7ccd9;
  font-size: 12px;
}

.link-btn.blue {
  color: #5aa8d6;
}

.edit-form {
  padding-right: 8px;
}

.edit-tip {
  margin: 2px 0 0 90px;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-4);
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
