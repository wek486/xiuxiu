<template>
  <div class="catalog-field">
    <span v-if="modelValue" class="selection">{{ modelValue.name }}</span>
    <el-button plain type="primary" :disabled="!serviceType" @click="open">
      {{ modelValue ? '更换设备或物品' : '选择设备或物品' }}
    </el-button>
  </div>

  <el-dialog v-model="visible" title="选择设备或物品" width="min(740px, 94vw)" append-to-body>
    <el-input v-model="keyword" :prefix-icon="Search" placeholder="搜索设备、物品或常用名称" clearable
      aria-label="搜索设备或物品" maxlength="80" @input="activeCategory = null" />
    <div v-if="error" class="catalog-message">
      <el-alert title="目录加载失败，请重试" type="error" :closable="false" />
      <el-button @click="fetchCatalog">重新加载</el-button>
    </div>
    <div v-else v-loading="loading" class="catalog-layout">
      <nav class="catalog-categories" aria-label="设备或物品分类">
        <button v-for="category in categories" :key="category.id ?? 'all'" type="button"
          :aria-pressed="activeCategory === category.id" @click="selectCategory(category.id)">
          {{ category.name }}
        </button>
      </nav>
      <div ref="resultsPanel" class="catalog-results" role="region" aria-label="可选设备或物品" tabindex="0">
        <el-empty v-if="!loading && !groups.length" :image-size="64"
          :description="keyword.trim() ? '没有匹配的设备或物品，请换个关键词' : '该分类暂无可选项目'" />
        <fieldset v-for="group in groups" :key="group.id" class="catalog-group">
          <legend>{{ group.name }}</legend>
          <label v-for="product in group.products" :key="product.id" class="catalog-choice">
            <span>
              <strong>{{ product.name }}</strong>
              <small>{{ product.serviceItem }}</small>
            </span>
            <input v-model="draftId" type="radio" :name="radioName" :value="product.id" />
          </label>
        </fieldset>
      </div>
    </div>
    <template #footer>
      <div class="catalog-footer">
        <span v-if="selected" class="selection" aria-live="polite">已选 {{ selected.name }}</span>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :disabled="!selected || loading || error" @click="confirm">确认选择</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { Search } from '@element-plus/icons-vue'
import { useId } from 'vue'
import { getCatalog } from '@/api/xiuxiu'

const props = defineProps({ modelValue: Object, serviceType: String })
const emit = defineEmits(['update:modelValue'])
const radioName = useId()
const visible = ref(false)
const loading = ref(false)
const error = ref(false)
const products = ref([])
const keyword = ref('')
const activeCategory = ref(null)
const draftId = ref(null)
const resultsPanel = ref()
let requestSequence = 0

const categories = computed(() => [
  { id: null, name: '全部' },
  ...new Map(products.value.map(product => [
    product.categoryId, { id: product.categoryId, name: product.categoryName }
  ])).values()
])
const selected = computed(() => products.value.find(product => product.id === draftId.value))
const groups = computed(() => {
  const tokens = keyword.value.trim().toLowerCase().split(/\s+/).filter(Boolean)
  const grouped = new Map()
  for (const product of products.value) {
    if (activeCategory.value !== null && product.categoryId !== activeCategory.value) continue
    const searchable = [product.name, product.categoryName, product.serviceItem, product.keywords].join(' ').toLowerCase()
    if (!tokens.every(token => searchable.includes(token))) continue
    if (!grouped.has(product.categoryId)) {
      grouped.set(product.categoryId, { id: product.categoryId, name: product.categoryName, products: [] })
    }
    grouped.get(product.categoryId).products.push(product)
  }
  return [...grouped.values()]
})

function selectCategory(id) {
  activeCategory.value = id
  if (resultsPanel.value) resultsPanel.value.scrollTop = 0
}

function open() {
  keyword.value = ''
  activeCategory.value = null
  draftId.value = props.modelValue?.id ?? null
  visible.value = true
  fetchCatalog()
}

async function fetchCatalog() {
  const sequence = ++requestSequence
  loading.value = true
  error.value = false
  products.value = []
  try {
    const response = await getCatalog(props.serviceType)
    if (sequence === requestSequence) products.value = response.data
  } catch {
    if (sequence === requestSequence) error.value = true
  } finally {
    if (sequence === requestSequence) loading.value = false
  }
}

function confirm() {
  if (!selected.value) return
  emit('update:modelValue', selected.value)
  visible.value = false
}
</script>

<style scoped>
.catalog-field, .catalog-footer { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.catalog-footer { justify-content: flex-end; }
.catalog-footer .selection { margin-right: auto; }
.catalog-footer .el-button { margin-left: 0; }
.selection { color: var(--el-text-color-primary); font-weight: 600; overflow-wrap: anywhere; }
.catalog-layout { display: grid; grid-template-columns: 138px minmax(0, 1fr); min-height: 180px; margin-top: 14px; border: 1px solid var(--el-border-color); border-radius: 8px; }
.catalog-categories { padding: 8px; overflow: auto; background: var(--el-fill-color-light); }
.catalog-categories button { display: block; width: 100%; padding: 10px; border: 0; border-radius: 5px; text-align: left; color: var(--el-text-color-primary); background: transparent; cursor: pointer; }
.catalog-categories button:hover, .catalog-categories button[aria-pressed="true"] { background: var(--el-color-primary-light-9); color: var(--el-color-primary-dark-2); }
.catalog-results { padding: 12px 16px; }
.catalog-categories, .catalog-results { max-height: min(46vh, 440px); overflow: auto; }
.catalog-group { min-width: 0; padding: 0; margin: 0 0 12px; border: 0; }
.catalog-group legend { padding: 4px 0; font-weight: 600; color: var(--el-text-color-primary); }
.catalog-choice { display: flex; align-items: center; justify-content: space-between; gap: 10px; padding: 10px; border-bottom: 1px solid var(--el-border-color-lighter); cursor: pointer; }
.catalog-choice:hover, .catalog-choice:has(input:checked) { background: var(--el-color-primary-light-9); }
.catalog-choice strong, .catalog-choice small { display: block; }
.catalog-choice strong { color: var(--el-text-color-primary); }
.catalog-choice small { margin-top: 3px; color: var(--el-text-color-regular); }
.catalog-choice input { width: 17px; height: 17px; flex: 0 0 auto; accent-color: var(--el-color-primary); }
.catalog-message { display: grid; gap: 10px; margin-top: 14px; }
@media (max-width: 560px) {
  .catalog-layout { grid-template-columns: minmax(0, 1fr); }
  .catalog-categories { display: flex; gap: 4px; }
  .catalog-categories button { width: auto; white-space: nowrap; }
  .catalog-results { padding-inline: 10px; }
}
</style>
