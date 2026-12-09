<template>
  <main class="app-container">
    <h2>服务区域管理</h2>
    <el-button type="primary" @click="edit()">新增区域</el-button>
    <el-table v-loading="loading" :data="rows" class="mt12" empty-text="暂无服务区域">
      <el-table-column label="区域名称" prop="name" min-width="180" />
      <el-table-column label="状态" min-width="100">
        <template #default="{ row }"><el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" width="100">
        <template #default="{ row }"><el-button link type="primary" @click="edit(row)">编辑</el-button></template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="form.id ? '编辑区域' : '新增区域'" width="min(450px, 92vw)">
      <el-form label-position="top" @submit.prevent="submit">
        <el-form-item label="区域名称" required><el-input v-model.trim="form.name" maxlength="80" /></el-form-item>
        <el-form-item label="服务状态">
          <el-radio-group v-model="form.enabled">
            <el-radio :value="true">启用</el-radio><el-radio :value="false">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" :disabled="!form.name" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </main>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { getOptions, saveRegion } from '@/api/xiuxiu'

const rows = ref([])
const form = ref({})
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)

async function load() {
  loading.value = true
  try {
    rows.value = (await getOptions()).regions
  } finally {
    loading.value = false
  }
}

function edit(row) {
  form.value = row ? { ...row, enabled: !!row.enabled } : { name: '', enabled: true }
  dialog.value = true
}

async function submit() {
  if (saving.value || !form.value.name) return
  saving.value = true
  try {
    await saveRegion(form.value)
    dialog.value = false
    ElMessage.success('服务区域已保存')
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
