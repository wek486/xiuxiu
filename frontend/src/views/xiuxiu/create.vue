<template>
  <main class="app-container">
    <h2>{{ fixedCategory ? fixedCategory.label + '下单' : '在线下单' }}</h2>
    <el-alert v-if="loaded && fixedCategory && !categoryEnabled" title="当前服务暂未开放" type="info" :closable="false" />
    <el-alert v-if="loaded && !regions.length" title="当前没有开放的服务区域" type="info" :closable="false" />
    <el-form v-loading="!loaded" ref="formRef" :model="form" :rules="rules" label-position="top" class="order-form">
      <div class="fields">
        <el-form-item v-if="!fixedCategory" label="服务主类目" prop="serviceType">
          <el-select v-model="form.serviceType" placeholder="请选择主类目">
            <el-option v-for="type in types" :key="type.value" :label="type.label" :value="type.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="设备或物品" prop="catalogProductId">
          <catalog-picker :key="form.serviceType" :model-value="selectedProduct" :service-type="form.serviceType"
            @update:model-value="selectProduct" />
        </el-form-item>
        <el-form-item label="服务区域" prop="regionId">
          <el-select v-model="form.regionId" placeholder="请选择">
            <el-option v-for="region in regions" :key="region.id" :label="region.name" :value="region.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="联系手机号" prop="contact">
          <el-input v-model.trim="form.contact" type="tel" maxlength="11" autocomplete="tel" placeholder="工作人员会用此号码联系你" />
          <router-link class="profile-link" to="/user/profile">管理账号手机号</router-link>
        </el-form-item>
      </div>
      <el-form-item label="详细地址" prop="address">
        <div class="address-field">
          <el-input v-model.trim="form.address" :readonly="!!mappedAddress" maxlength="255"
            placeholder="填写小区、道路和门牌号" />
          <el-button plain type="primary" :loading="locating" @click="locateCurrentAddress">
            {{ mappedAddress ? '重新定位' : '定位当前位置' }}
          </el-button>
          <el-button v-if="mappedAddress" @click="useManualAddress">手动编辑</el-button>
        </div>
        <p v-if="locationMessage" role="status" class="location-message">{{ locationMessage }}</p>
      </el-form-item>
      <el-form-item v-if="mappedAddress" label="楼栋、单元和门牌（选填）">
        <el-input v-model.trim="addressExtra" :maxlength="Math.max(0, 254 - form.address.length)"
          placeholder="例如 3 栋 2 单元 502" />
      </el-form-item>
      <el-form-item label="服务说明" prop="description">
        <el-input v-model.trim="form.description" type="textarea" :rows="4" maxlength="1000" show-word-limit />
      </el-form-item>
      <el-form-item label="现场照片（选填）">
        <image-upload v-model="form.images" />
      </el-form-item>
      <el-button type="primary" :loading="saving" :disabled="!loaded || locating || !regions.length || !categoryEnabled" @click="submit">提交订单</el-button>
    </el-form>
  </main>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { createOrder, getOptions, locateAddress } from '@/api/xiuxiu'
import { getUserProfile } from '@/api/system/user'
import CatalogPicker from './components/CatalogPicker.vue'

const router = useRouter()
const route = useRoute()
const categories = {
  'create-repair': { value: 'repair', label: '维修' },
  'create-install': { value: 'install', label: '安装' },
  'create-recycle': { value: 'recycle', label: '回收' }
}
const fixedCategory = computed(() => categories[route.path.split('/').filter(Boolean).at(-1)])
const formRef = ref()
const form = reactive({})
const saving = ref(false)
const loaded = ref(false)
const regions = ref([])
const locating = ref(false)
const addressLocationAvailable = ref(false)
const locationMessage = ref('')
const mappedAddress = ref(null)
const addressExtra = ref('')
const types = ref([])
const selectedProduct = ref(null)
const categoryEnabled = computed(() => fixedCategory.value
  ? types.value.some(type => type.value === fixedCategory.value.value)
  : types.value.length > 0)

watch(fixedCategory, category => {
  form.serviceType = category?.value
  formRef.value?.clearValidate('serviceType')
}, { immediate: true })
const rules = Object.fromEntries(Object.entries({
  serviceType: '请选择服务主类目',
  catalogProductId: '请选择设备或物品',
  regionId: '请选择服务区域',
  contact: '请填写联系手机号',
  address: '请填写详细地址',
  description: '请填写服务说明'
}).map(([key, message]) => [key, [{ required: true, message, trigger: ['blur', 'change'] }]]))

rules.contact.push({ pattern: /^1[3-9]\d{9}$/, message: '请输入有效的 11 位手机号', trigger: 'blur' })

onMounted(async () => {
  getUserProfile().then(({ data }) => {
    if (form.contact == null && data?.phonenumber) form.contact = data.phonenumber
  }).catch(() => {})
  try {
    const options = await getOptions()
    regions.value = options.regions.filter(region => region.enabled)
    types.value = options.types
    addressLocationAvailable.value = options.addressLocationAvailable
  } finally {
    loaded.value = true
  }
})

watch(() => form.serviceType, () => {
  selectedProduct.value = null
  form.catalogProductId = null
  formRef.value?.clearValidate('catalogProductId')
})

function selectProduct(product) {
  selectedProduct.value = product
  form.catalogProductId = product.id
  formRef.value?.clearValidate('catalogProductId')
}

async function locateCurrentAddress() {
  if (locating.value) return
  if (!addressLocationAvailable.value) {
    locationMessage.value = '高德定位服务尚未配置，请手动填写地址。'
    return
  }
  if (!window.isSecureContext || !navigator.geolocation) {
    locationMessage.value = '当前页面无法定位，请使用 HTTPS 或 localhost，或手动填写。'
    return
  }

  const originalAddress = form.address
  const originalExtra = addressExtra.value
  locating.value = true
  locationMessage.value = '正在获取当前位置…'
  try {
    const position = await new Promise((resolve, reject) => {
      navigator.geolocation.getCurrentPosition(resolve, reject, {
        enableHighAccuracy: true, timeout: 10000, maximumAge: 0
      })
    })
    const response = await locateAddress({
      longitude: position.coords.longitude, latitude: position.coords.latitude
    })
    if (originalAddress !== form.address || originalExtra !== addressExtra.value) {
      locationMessage.value = '已保留你刚刚编辑的地址。'
      return
    }

    const samePoint = mappedAddress.value?.address === response.data.address
    selectAddress(response.data)
    if (samePoint) addressExtra.value = originalExtra
    locationMessage.value = '已定位，请核对地址并补充门牌。'
  } catch (error) {
    locationMessage.value = error.code === 1
      ? '浏览器未允许定位，请开启位置权限或手动填写。'
      : '暂未获取当前位置，请重试或手动填写。'
  } finally {
    locating.value = false
  }
}

function selectAddress(place) {
  mappedAddress.value = place
  addressExtra.value = ''
  form.address = place.address.slice(0, 255)
  formRef.value?.clearValidate('address')
}

function useManualAddress() {
  form.address = [form.address, addressExtra.value].filter(Boolean).join(' ')
  addressExtra.value = ''
  mappedAddress.value = null
  locationMessage.value = ''
}

async function submit() {
  if (saving.value || !categoryEnabled.value || !(await formRef.value.validate().catch(() => false))) return
  saving.value = true
  try {
    await createOrder({
      ...form,
      address: [form.address, addressExtra.value].filter(Boolean).join(' '),
      addressLongitude: mappedAddress.value?.longitude,
      addressLatitude: mappedAddress.value?.latitude
    })
    ElMessage.success('订单已提交')
    await router.push('/xiuxiu/mine')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.order-form { max-width: 760px; }
.address-field { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; width: 100%; }
.address-field :deep(.el-input) { flex: 1 1 250px; }
.address-field .el-button { margin-left: 0; }
.profile-link { color: var(--el-color-primary-dark-2); }
.location-message { width: 100%; margin: 4px 0 0; color: var(--el-text-color-regular); }
.fields { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 20px; }
@media (max-width: 600px) { .fields { grid-template-columns: 1fr; } }
</style>
