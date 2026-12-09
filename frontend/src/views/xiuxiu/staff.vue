<template>
  <main class="app-container">
    <h2>工作人员管理</h2>
    <p>每条配置对应一个区域和一个岗位。同一名工作人员可以添加多条配置。</p>
    <el-button type="primary" @click="open(true)">新增工作人员</el-button>
    <el-button @click="open(false)">添加服务范围</el-button>
    <el-table v-loading="loading" :data="rows" class="mt12" empty-text="暂无工作人员配置">
      <el-table-column label="工作人员" prop="workerName" min-width="135" />
      <el-table-column label="登录账号" prop="username" min-width="125" />
      <el-table-column label="手机号" min-width="135">
        <template #default="{ row }">
          <el-link v-if="row.phone" :href="'tel:' + row.phone" type="primary">{{ row.phone }}</el-link>
          <span v-else>未填写</span>
        </template>
      </el-table-column>
      <el-table-column label="区域" prop="regionName" min-width="125" />
      <el-table-column label="岗位" min-width="100">
        <template #default="{ row }">{{ labelFor(row.serviceType) }}</template>
      </el-table-column>
      <el-table-column label="操作" min-width="165">
        <template #default="{ row }">
          <el-button type="primary" link :disabled="saving" @click="editPhone(row)">修改手机号</el-button>
          <el-button type="danger" link :disabled="saving" @click="remove(row)">移除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="creating ? '新增工作人员' : '添加服务范围'" width="min(450px, 92vw)">
      <el-alert v-if="!creating && !workers.length" title="请先新增工作人员" type="info" :closable="false" />
      <el-alert v-if="!regions.length" title="请先创建并启用服务区域" type="info" :closable="false" />
      <el-form label-position="top">
        <template v-if="creating">
          <el-form-item label="工作人员姓名" required>
            <el-input v-model.trim="form.name" maxlength="30" />
          </el-form-item>
          <el-form-item label="登录账号" required>
            <el-input v-model.trim="form.username" maxlength="20" placeholder="字母、数字或下划线" />
          </el-form-item>
          <el-form-item label="手机号" required>
            <el-input v-model.trim="form.phone" type="tel" maxlength="11" placeholder="请输入 11 位手机号" />
          </el-form-item>
          <el-form-item label="初始密码" required>
            <el-input v-model="form.password" type="password" show-password maxlength="20" placeholder="5 至 20 个字符" autocomplete="new-password" />
          </el-form-item>
        </template>
        <el-form-item v-else label="工作人员" required>
          <el-select v-model="form.userId" filterable placeholder="请选择工作人员">
            <el-option v-for="worker in workers" :key="worker.id" :value="worker.id" :label="worker.name + ' · ' + worker.username" />
          </el-select>
        </el-form-item>
        <el-form-item label="区域" required>
          <el-select v-model="form.regionId" filterable placeholder="请选择区域">
            <el-option v-for="region in regions" :key="region.id" :value="region.id" :label="region.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="岗位" required>
          <el-select v-model="form.serviceType" placeholder="请选择岗位">
            <el-option v-for="type in types" :key="type.value" :value="type.value" :label="type.label" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" :disabled="!canSave" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </main>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { addStaff, createWorker, getOptions, getStaff, getWorkers, removeStaff, updateWorkerPhone } from '@/api/xiuxiu'

const rows = ref([])
const workers = ref([])
const regions = ref([])
const types = ref([])
const form = ref({})
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)
const creating = ref(false)
const mobilePattern = /^1[3-9]\d{9}$/
const canSave = computed(() => !!(form.value.regionId && form.value.serviceType &&
  (creating.value
    ? form.value.name && form.value.username && mobilePattern.test(form.value.phone) && form.value.password?.trim() && form.value.password.length >= 5
    : form.value.userId)))

function labelFor(type) {
  return types.value.find(option => option.value === type)?.label || ({ repair: '维修', install: '安装', recycle: '回收' }[type] ?? type)
}

async function load() {
  loading.value = true
  try {
    const [staff, options] = await Promise.all([getStaff(), getOptions()])
    rows.value = staff.data
    regions.value = options.regions.filter(region => region.enabled)
    types.value = options.types
  } finally {
    loading.value = false
  }
}

async function open(create) {
  if (!create) workers.value = (await getWorkers()).data
  creating.value = create
  form.value = {}
  dialog.value = true
}

async function submit() {
  if (saving.value || !canSave.value) return
  saving.value = true
  try {
    if (creating.value) await createWorker(form.value)
    else await addStaff(form.value)
    form.value = {}
    dialog.value = false
    ElMessage.success(creating.value ? '工作人员已新增' : '服务范围已添加')
    await load()
  } finally {
    saving.value = false
  }
}

async function editPhone(row) {
  const result = await ElMessageBox.prompt('为 ' + row.workerName + ' 填写手机号', '修改手机号', {
    inputValue: row.phone || '', inputType: 'tel', inputValidator: value => mobilePattern.test(value?.trim() || '') || '请输入有效的 11 位手机号',
    confirmButtonText: '保存', cancelButtonText: '取消'
  }).catch(() => null)
  if (!result || saving.value) return

  saving.value = true
  try {
    await updateWorkerPhone(row.userId, result.value.trim())
    ElMessage.success('手机号已更新')
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  const confirmed = await ElMessageBox.confirm(
    '移除后，该人员将无法接收此范围的新订单。', '移除服务范围？',
    { confirmButtonText: '确认移除', cancelButtonText: '取消' }
  ).catch(() => false)
  if (!confirmed || saving.value) return
  saving.value = true
  try {
    await removeStaff({ userId: row.userId, regionId: row.regionId, serviceType: row.serviceType })
    ElMessage.success('服务范围已移除')
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
