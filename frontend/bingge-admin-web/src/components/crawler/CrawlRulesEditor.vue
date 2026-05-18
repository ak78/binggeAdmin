<template>
  <div class="crawl-rules-editor">
    <el-alert type="info" :closable="false" show-icon class="hint">
      用 CSS 选择器从页面提取字段。示例：标题用 <code>h1</code>，链接列表用 <code>a.item</code>。
    </el-alert>

    <div v-for="(item, index) in selectorRows" :key="index" class="selector-row">
      <el-input v-model="item.name" placeholder="字段名，如 title" class="field-name" />
      <el-input v-model="item.selector" placeholder="CSS 选择器，如 h1 或 .price" class="field-selector" />
      <el-button type="danger" link :disabled="selectorRows.length <= 1" @click="removeRow(index)">
        删除
      </el-button>
    </div>

    <el-button type="primary" link @click="addRow">+ 添加字段</el-button>

    <el-collapse class="advanced">
      <el-collapse-item title="高级：查看/编辑 JSON" name="json">
        <el-input v-model="jsonText" type="textarea" :rows="6" @blur="syncFromJson" />
      </el-collapse-item>
    </el-collapse>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'

interface SelectorRow {
  name: string
  selector: string
}

const props = defineProps<{
  modelValue: Record<string, unknown>
}>()

const emit = defineEmits<{
  'update:modelValue': [value: Record<string, unknown>]
}>()

const selectorRows = ref<SelectorRow[]>([{ name: 'title', selector: 'h1' }])
const jsonText = ref('')

function rowsToRules(): Record<string, unknown> {
  const selectors: Record<string, string> = {}
  for (const row of selectorRows.value) {
    const name = row.name.trim()
    const sel = row.selector.trim()
    if (name && sel) {
      selectors[name] = sel
    }
  }
  return { selectors }
}

function emitRules() {
  emit('update:modelValue', rowsToRules())
  jsonText.value = JSON.stringify(rowsToRules(), null, 2)
}

function addRow() {
  selectorRows.value.push({ name: '', selector: '' })
}

function removeRow(index: number) {
  selectorRows.value.splice(index, 1)
  emitRules()
}

function syncFromJson() {
  try {
    const parsed = JSON.parse(jsonText.value || '{}') as Record<string, unknown>
    loadFromRules(parsed)
    emit('update:modelValue', parsed)
  } catch {
    // 保持原值
  }
}

function loadFromRules(rules: Record<string, unknown>) {
  const selectors = (rules.selectors ?? {}) as Record<string, string>
  const keys = Object.keys(selectors)
  if (keys.length) {
    selectorRows.value = keys.map((k) => ({ name: k, selector: selectors[k] }))
  } else {
    selectorRows.value = [{ name: 'title', selector: 'h1' }]
  }
  jsonText.value = JSON.stringify(rules, null, 2)
}

watch(
  () => props.modelValue,
  (val) => {
    if (val && Object.keys(val).length) {
      loadFromRules(val)
    }
  },
  { immediate: true, deep: true }
)

watch(selectorRows, emitRules, { deep: true })
</script>

<style scoped lang="scss">
.crawl-rules-editor {
  width: 100%;
}

.hint {
  margin-bottom: 12px;

  code {
    background: #f0f2f5;
    padding: 0 4px;
    border-radius: 2px;
  }
}

.selector-row {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
  align-items: center;
}

.field-name {
  width: 140px;
  flex-shrink: 0;
}

.field-selector {
  flex: 1;
}

.advanced {
  margin-top: 12px;
}
</style>
