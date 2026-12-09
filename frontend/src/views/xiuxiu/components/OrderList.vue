<template>
  <main class="app-container">
    <h2>{{ title }}</h2>
    <el-form :inline="true" @submit.prevent="search">
      <el-form-item label="订单号">
        <el-input v-model.trim="query.orderNo" placeholder="输入订单号" clearable class="filter" />
      </el-form-item>
      <el-form-item label="区域">
        <el-select v-model="query.regionId" placeholder="全部区域" clearable class="filter">
          <el-option v-for="region in regions" :key="region.id" :label="region.name" :value="region.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="服务">
        <el-select v-model="query.serviceType" placeholder="全部服务" clearable class="filter">
          <el-option v-for="type in types" :key="type.value" :label="type.label" :value="type.value" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="scope !== 'available'" label="状态">
        <el-select v-model="query.status" placeholder="全部状态" clearable class="filter">
          <el-option v-for="(label, key) in statuses" :key="key" :label="label" :value="key" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" native-type="submit">查询</el-button></el-form-item>
    </el-form>
    <el-table v-loading="loading" :data="rows" :empty-text="scope === 'available' ? '当前没有匹配的待接订单' : '暂无订单'">
      <el-table-column label="订单号" prop="orderNo" min-width="150" show-overflow-tooltip />
      <el-table-column label="服务项目" min-width="140">
        <template #default="{ row }">{{ serviceLabel(row.serviceType, row.serviceItem) }}</template>
      </el-table-column>
      <el-table-column label="区域" prop="regionName" min-width="100" show-overflow-tooltip />
      <el-table-column v-if="scope !== 'available'" label="设备或物品" prop="itemName" min-width="135" show-overflow-tooltip />
      <el-table-column v-else label="需求摘要" prop="itemName" min-width="135" show-overflow-tooltip />
      <el-table-column label="状态" min-width="124">
        <template #default="{ row }">
          <el-tag :type="row.status === 'DONE' ? 'success' : row.status === 'CANCELLED' ? 'info' : 'primary'">
            {{ statuses[row.status] }}
          </el-tag>
          <div v-if="scope === 'manage' && row.status === 'OPEN' && !row.hasEligible" class="unmatched">暂无可接人员</div>
        </template>
      </el-table-column>
      <el-table-column v-if="scope !== 'available'" label="负责人" prop="workerName" min-width="100" show-overflow-tooltip />
      <el-table-column v-if="scope === 'manage'" label="客户手机号" prop="contact" min-width="135" />
      <el-table-column label="下单时间" min-width="160">
        <template #default="{ row }">{{ parseTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button v-if="scope === 'available'" type="primary" link :loading="claiming === row.id"
            :disabled="claiming !== null" @click="claim(row)">接单</el-button>
          <el-button v-else type="primary" link @click="openDetail(row.id)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>
    <pagination v-show="total > 0" :total="total" v-model:page="query.pageNum" v-model:limit="query.pageSize" @pagination="load" />

    <el-drawer v-model="drawer" title="订单详情" :size="drawerSize" destroy-on-close>
      <div v-if="detail" class="detail">
        <section v-if="scope === 'mine'" class="order-progress" aria-label="订单进度">
          <div class="progress-head">
            <h3>{{ progressMessages[detail.status]?.title || statuses[detail.status] }}</h3>
            <el-button link type="primary" :loading="refreshing" @click="refreshDetail">刷新进度</el-button>
          </div>
          <p class="progress-summary" aria-live="polite">{{ progressMessages[detail.status]?.description }}</p>
          <ol v-if="currentStep >= 0" class="progress-steps">
            <li v-for="(step, index) in progressSteps" :key="step.status"
              :class="{ current: index === currentStep, complete: index < currentStep && stepRecorded(step.status) }"
              :aria-current="index === currentStep ? 'step' : undefined">
              <span>{{ step.label }}</span>
              <small v-if="step.status === 'EN_ROUTE' && index < currentStep && !stepRecorded(step.status)">未记录</small>
            </li>
          </ol>
        </section>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="订单号">{{ detail.orderNo }}</el-descriptions-item>
          <el-descriptions-item v-if="scope !== 'mine'" label="状态">{{ statuses[detail.status] }}</el-descriptions-item>
          <el-descriptions-item label="服务">{{ serviceLabel(detail.serviceType, detail.serviceItem) }}</el-descriptions-item>
          <el-descriptions-item label="设备或物品">{{ detail.itemName }}</el-descriptions-item>
          <el-descriptions-item label="地址">
            {{ detail.regionName }}　{{ detail.address }}
            <el-link v-if="navigation" :href="navigation.url" type="primary" target="_blank" rel="noopener noreferrer">
              {{ navigation.label }}
            </el-link>
          </el-descriptions-item>
          <el-descriptions-item label="客户手机号">
            <el-link v-if="isMobile(detail.contact)" :href="'tel:' + detail.contact" type="primary">{{ detail.contact }}</el-link>
            <span v-else>{{ detail.contact || '未填写' }}</span>
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.workerId && ['mine','manage'].includes(scope)" label="工作人员手机号">
            <el-link v-if="isMobile(detail.workerPhone)" :href="'tel:' + detail.workerPhone" type="primary">{{ detail.workerPhone }}</el-link>
            <span v-else>{{ detail.workerPhone || '未提供' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="负责人">{{ detail.workerName || '待分配' }}</el-descriptions-item>
          <el-descriptions-item label="服务说明">{{ detail.description }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.images" label="现场照片"><image-upload :model-value="detail.images" disabled :is-show-tip="false" /></el-descriptions-item>
        </el-descriptions>
        <section v-if="actions.length">
          <el-button v-for="action in actions" :key="action" :type="['reject', 'cancel', 'release'].includes(action) ? 'default' : 'primary'"
            @click="prepare(action)">{{ actionLabel(action) }}</el-button>
        </section>
        <section>
          <h3>操作记录</h3>
          <el-timeline>
            <el-timeline-item v-for="event in detail.history" :key="event.id" :timestamp="parseTime(event.createdAt)">
              {{ events[event.action] }} · {{ event.actorName || '已停用账号' }}
              <p v-if="event.workerName && ['assign', 'claim'].includes(event.action)">
                <template v-if="event.previousWorkerName">{{ event.previousWorkerName }} → </template>{{ event.workerName }}
              </p>
              <p v-if="event.note">{{ event.note }}</p>
              <image-upload v-if="event.images" :model-value="event.images" disabled :is-show-tip="false" />
            </el-timeline-item>
          </el-timeline>
        </section>
      </div>
    </el-drawer>

    <el-dialog v-model="dialog" :title="actionLabel(pending)" width="min(500px, 92vw)">
      <el-form label-position="top">
        <el-form-item v-if="pending === 'assign'" label="工作人员" required>
          <el-select v-model="input.workerId" filterable placeholder="选择匹配的工作人员">
            <el-option v-for="worker in workers" :key="worker.id" :value="worker.id" :label="worker.name + ' · ' + worker.username" />
          </el-select>
          <el-alert v-if="!workers.length" title="当前没有其他符合区域和岗位配置的工作人员" type="info" :closable="false" />
        </el-form-item>
        <el-form-item v-if="['submit', 'reject', 'release'].includes(pending)" :label="pending === 'submit' ? '服务结果' : pending === 'release' ? '放弃原因' : '退回原因'" required>
          <el-input v-model.trim="input.note" type="textarea" :rows="4" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item v-if="pending === 'submit'" label="完工照片（选填）"><image-upload v-model="input.images" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">返回</el-button>
        <el-button type="primary" :loading="acting" :disabled="!canSubmit" @click="confirmAction">确认</el-button>
      </template>
    </el-dialog>
  </main>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { parseTime } from '@/utils/ruoyi'
import { getOptions, getWorkers, listOrders, orderAction, orderDetail } from '@/api/xiuxiu'

const props = defineProps({ scope: String, title: String })
const statuses = { OPEN: '待接单', ASSIGNED: '已接单', EN_ROUTE: '赶往中', SERVING: '服务中', REVIEW: '待确认', DONE: '已完成', CANCELLED: '已取消' }
const events = { create: '提交订单', claim: '接单', assign: '分配人员', depart: '开始赶往', start: '开始服务',
  submit: '提交结果', accept: '确认完成', reject: '退回处理', cancel: '取消订单', release: '放弃接单' }
const progressSteps = [
  { status: 'OPEN', label: '待接单' },
  { status: 'ASSIGNED', label: '已接单' },
  { status: 'EN_ROUTE', label: '赶往中' },
  { status: 'SERVING', label: '服务中' },
  { status: 'REVIEW', label: '待确认' },
  { status: 'DONE', label: '已完成' }
]
const progressMessages = {
  OPEN: { title: '等待师傅接单', description: '订单已提交，正在等待符合区域和岗位要求的师傅接单。' },
  ASSIGNED: { title: '师傅已接单', description: '已有师傅负责，师傅出发后会更新进度。' },
  EN_ROUTE: { title: '师傅正在赶往', description: '师傅已确认出发，请留意电话。' },
  SERVING: { title: '正在服务', description: '师傅已开始处理，提交服务结果后会请你确认。' },
  REVIEW: { title: '等待你确认', description: '师傅已提交服务结果，请查看后确认完成。' },
  DONE: { title: '服务已完成', description: '你已确认此次服务。' },
  CANCELLED: { title: '订单已取消', description: '这笔订单已结束，不会安排上门。' }
}
const query = reactive({ scope: props.scope, pageNum: 1, pageSize: 10 })
const regions = ref([])
const types = ref([])
const rows = ref([])
const total = ref(0)
const loading = ref(false)
const drawer = ref(false)
const detail = ref(null)
const claiming = ref(null)
const dialog = ref(false)
const pending = ref('')
const workers = ref([])
const input = ref({})
const acting = ref(false)
const drawerSize = 'min(580px, 100vw)'
let loadSequence = 0
let detailRequest = 0
let progressTimer
const refreshing = ref(false)
const currentStep = computed(() => progressSteps.findIndex(step => step.status === detail.value?.status))

function stepRecorded(status) {
  return status !== 'EN_ROUTE' || detail.value?.history.some(event => event.action === 'depart')
}

const navigation = computed(() => {
  const order = detail.value
  if (props.scope !== 'assigned' || !order?.address || !['ASSIGNED', 'EN_ROUTE', 'SERVING'].includes(order.status)) return null
  if (order.addressLongitude != null && order.addressLatitude != null) {
    const name = order.address.replaceAll(',', '，')
    const query = new URLSearchParams({
      to: [order.addressLongitude, order.addressLatitude, name].join(','), mode: 'car', src: 'xiuxiu', callnative: '1'
    })
    return { label: '上门导航', url: 'https://uri.amap.com/navigation?' + query.toString() }
  }
  const query = new URLSearchParams({ keyword: order.address, src: 'xiuxiu', callnative: '1' })
  return { label: '在高德地图搜索地址', url: 'https://uri.amap.com/search?' + query.toString() }
})

const actions = computed(() => {
  const status = detail.value?.status
  if (props.scope === 'manage') return ['OPEN', 'ASSIGNED'].includes(status) ? ['assign'] : []
  if (props.scope === 'assigned') return { ASSIGNED: ['depart', 'release'], EN_ROUTE: ['start', 'release'], SERVING: ['submit'] }[status] || []
  return { OPEN: ['cancel'], ASSIGNED: ['cancel'], EN_ROUTE: ['cancel'], REVIEW: ['accept', 'reject'] }[status] || []
})

const canSubmit = computed(() => {
  if (pending.value === 'assign') return !!input.value.workerId
  return !!input.value.note
})

const isMobile = value => /^1[3-9]\d{9}$/.test(value)

function actionLabel(action) {
  if (action === 'assign') return detail.value?.status === 'ASSIGNED' ? '改派' : '指派'
  return events[action]
}
function serviceLabel(type, item) {
  const category = types.value.find(option => option.value === type)?.label || ({ repair: '维修', install: '安装', recycle: '回收' }[type] ?? type)
  return item ? category + ' / ' + item : category
}

async function load() {
  const sequence = ++loadSequence
  loading.value = true
  try {
    const response = await listOrders(query)
    if (sequence === loadSequence) {
      rows.value = response.data.rows
      total.value = response.data.total
    }
  } finally {
    if (sequence === loadSequence) loading.value = false
  }
}

function search() {
  query.pageNum = 1
  return load()
}

async function openDetail(id) {
  const requestId = ++detailRequest
  const response = await orderDetail(id)
  if (requestId !== detailRequest) return
  detail.value = response.data
  drawer.value = true
}

async function refreshDetail() {
  if (!drawer.value || acting.value || !detail.value || refreshing.value) return
  const id = detail.value.id
  const requestId = detailRequest
  refreshing.value = true
  try {
    const response = await orderDetail(id)
    if (drawer.value && detailRequest === requestId && !acting.value) detail.value = response.data
  } catch {
    clearInterval(progressTimer)
  } finally {
    refreshing.value = false
  }
}

watch([drawer, () => detail.value?.status], ([open, status]) => {
  clearInterval(progressTimer)
  if (props.scope !== 'mine' || !open || ['DONE', 'CANCELLED'].includes(status)) return
  progressTimer = setInterval(() => {
    if (!document.hidden) refreshDetail()
  }, 15000)
})

onUnmounted(() => clearInterval(progressTimer))

async function claim(row) {
  const confirmed = await ElMessageBox.confirm('接单后，可在「我的任务」查看详细地址和联系方式。', '接下这笔订单？', {
    confirmButtonText: '确认接单', cancelButtonText: '返回'
  }).catch(() => false)
  if (!confirmed || claiming.value !== null) return
  claiming.value = row.id
  try {
    await orderAction(row.id, 'claim')
    ElMessage.success('接单成功，请到「我的任务」查看')
  } finally {
    claiming.value = null
    await load()
  }
}

async function prepare(action) {
  if (acting.value) return
  if (['depart', 'start', 'accept', 'cancel'].includes(action)) {
    const confirmed = await ElMessageBox.confirm('确认' + actionLabel(action) + '？', actionLabel(action), {
      confirmButtonText: '确认', cancelButtonText: '返回'
    }).catch(() => false)
    if (confirmed) await applyAction(action)
    return
  }
  if (action === 'assign') {
    workers.value = (await getWorkers(detail.value.id)).data.filter(worker => worker.id !== detail.value.workerId)
  }
  pending.value = action
  input.value = {}
  dialog.value = true
}

async function confirmAction() {
  if (!canSubmit.value) return
  await applyAction(pending.value, input.value)
  dialog.value = false
}

async function applyAction(action, data) {
  if (acting.value) return
  acting.value = true
  const id = detail.value.id
  try {
    await orderAction(id, action, data)
    ElMessage.success('订单已更新')
    if (action === 'release') {
      drawer.value = false
      await load()
    } else {
      await Promise.all([load(), openDetail(id)])
    }
  } finally {
    acting.value = false
  }
}

onMounted(() => {
  getOptions().then(options => {
    regions.value = options.regions
    types.value = options.types
  })
  load()
})
</script>

<style scoped>
.filter { width: 145px; }
.detail { display: grid; gap: 20px; overflow-wrap: anywhere; }
.unmatched { margin-top: 4px; color: var(--el-text-color-regular); }
.order-progress { padding: 14px 16px; border: 1px solid var(--el-border-color); border-radius: 8px; }
.progress-head { display: flex; align-items: baseline; justify-content: space-between; gap: 8px; }
.progress-head h3 { margin: 0; color: var(--el-text-color-primary); }
.progress-summary { margin: 7px 0 0; color: var(--el-text-color-regular); }
.progress-steps { display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); padding: 0; margin: 16px 0 0; list-style: none; }
.progress-steps li { position: relative; padding-top: 18px; text-align: center; font-size: 13px; color: var(--el-text-color-regular); }
.progress-steps li::before { content: ''; position: absolute; top: 0; left: calc(50% - 5px); width: 10px; height: 10px; border-radius: 50%; background: var(--el-border-color-darker); z-index: 1; }
.progress-steps li:not(:last-child)::after { content: ''; position: absolute; top: 4px; left: 50%; width: 100%; height: 2px; background: var(--el-border-color); }
.progress-steps li.current, .progress-steps li.complete { color: var(--el-color-primary-dark-2); }
.progress-steps li.current { font-weight: 700; }
.progress-steps li.current::before, .progress-steps li.complete::before { background: var(--el-color-primary); }
.progress-steps small { display: block; margin-top: 2px; }
@media (max-width: 480px) {
  .progress-steps { grid-template-columns: repeat(3, minmax(0, 1fr)); row-gap: 12px; }
  .progress-steps li:nth-child(3)::after { display: none; }
}
</style>
