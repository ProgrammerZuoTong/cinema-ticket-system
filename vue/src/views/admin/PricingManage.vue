<template>
  <div class="page-card">
    <div class="toolbar">
      <div>
        <div class="toolbar-title">价格策略</div>
        <div class="toolbar-sub">座位单价 = 排片票价 × 分区系数 × 座位类型系数；关闭策略后统一按排片票价。</div>
      </div>
      <el-button type="primary" :loading="saving" @click="save">保存策略</el-button>
    </div>

    <el-form v-loading="loading" label-width="140px" class="pricing-form">
      <el-row :gutter="18">
        <el-col :span="12">
          <el-form-item label="策略名称">
            <el-input v-model="form.name" maxlength="40" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="是否启用">
            <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="关闭" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-divider content-position="left">排区系数（相对排片票价）</el-divider>
      <el-row :gutter="18">
        <el-col :span="8">
          <el-form-item label="前排系数">
            <el-input-number v-model="form.frontRatio" :min="0.5" :max="3" :step="0.05" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="中排系数">
            <el-input-number v-model="form.middleRatio" :min="0.5" :max="3" :step="0.05" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="后排系数">
            <el-input-number v-model="form.backRatio" :min="0.5" :max="3" :step="0.05" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="18">
        <el-col :span="12">
          <el-form-item label="前排占行数(%)">
            <el-input-number v-model="form.frontPercent" :min="0" :max="45" :step="5" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="后排占行数(%)">
            <el-input-number v-model="form.backPercent" :min="0" :max="45" :step="5" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-divider content-position="left">特殊座位系数</el-divider>
      <el-row :gutter="18">
        <el-col :span="12">
          <el-form-item label="情侣座系数">
            <el-input-number v-model="form.coupleRatio" :min="0.5" :max="3" :step="0.05" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="VIP 座系数">
            <el-input-number v-model="form.vipRatio" :min="0.5" :max="3" :step="0.05" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>

      <div class="calc-note">
        示例：排片票价 ¥40，中排普通座 = 40 × {{ form.middleRatio }} = ¥{{ (40 * form.middleRatio).toFixed(2) }}；
        前排普通座 = ¥{{ (40 * form.frontRatio).toFixed(2) }}；VIP 中排 = ¥{{ (40 * form.middleRatio * form.vipRatio).toFixed(2) }}。
      </div>
    </el-form>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getPricing, updatePricing } from '../../api/admin'

const loading = ref(false)
const saving = ref(false)
const form = reactive({
  name: '默认价格策略',
  frontRatio: 0.9,
  middleRatio: 1,
  backRatio: 0.9,
  coupleRatio: 1.2,
  vipRatio: 1.3,
  frontPercent: 25,
  backPercent: 25,
  enabled: 1
})

async function load() {
  loading.value = true
  try {
    const res = await getPricing()
    Object.assign(form, res.data || {})
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

async function save() {
  saving.value = true
  try {
    const res = await updatePricing({ ...form })
    Object.assign(form, res.data || {})
    ElMessage.success('价格策略已保存，新的选座将按新价格计算')
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page-card { background: #fff; border-radius: 12px; padding: 18px 20px; box-shadow: 0 1px 4px rgba(20, 24, 40, 0.04); }
.toolbar { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; margin-bottom: 16px; }
.toolbar-title { font-size: 16px; font-weight: 700; color: var(--ink); }
.toolbar-sub { margin-top: 4px; font-size: 12px; color: var(--text-3); }
.pricing-form { max-width: 860px; }
.calc-note { margin: 8px 0 0 140px; padding: 10px 12px; background: #f5fbff; border: 1px dashed #cfe8f7; border-radius: 10px; font-size: 12px; color: var(--text-2); line-height: 1.8; }
</style>
