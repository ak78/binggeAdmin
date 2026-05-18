<template>
  <div class="field-rows">
    <div v-for="(item, index) in localFields" :key="index" class="field-row">
      <el-input v-model="item.name" placeholder="字段名" class="field-name" @change="emitFields" />
      <el-input v-model="item.selector" placeholder="CSS 选择器" class="field-selector" @change="emitFields" />
      <el-button
        type="primary"
        link
        :disabled="!pickerAvailable"
        :class="{ 'is-active': pickingActive && pickingRowIndex === index }"
        @click="pickFromPage(index)"
      >
        {{ pickingActive && pickingRowIndex === index ? '点选中…' : '点选' }}
      </el-button>
      <el-button
        type="primary"
        link
        :loading="probingIndex === index"
        :disabled="!item.selector.trim() || !targetUrl?.trim()"
        @click="probeField(index)"
      >
        试选
      </el-button>
      <el-button type="danger" link :disabled="localFields.length <= 1" @click="removeRow(index)">
        删除
      </el-button>
    </div>
    <div v-if="lastProbeSamples.length" class="probe-result">
      <el-text type="success" size="small">匹配 {{ lastProbeCount }} 条，样例：</el-text>
      <div v-for="(s, i) in lastProbeSamples" :key="i" class="sample">{{ s }}</div>
    </div>
    <el-button type="primary" link @click="addRow">+ 添加字段</el-button>
  </div>
</template>

<script setup lang="ts">
import { computed, inject, ref, unref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { probeSelector } from '@/api/modules/crawler/task'
import { PREVIEW_PICKER_KEY } from '@/constants/previewPicker'
import type { CrawlFieldRow } from '@/types/crawlRules'

const props = defineProps<{
  fields: CrawlFieldRow[]
  targetUrl: string
  crawlRulesPayload: Record<string, unknown>
  /** 与上方预览一致的页面地址（试选/点选校验用） */
  previewUrl?: string
}>()

const emit = defineEmits<{
  'update:fields': [value: CrawlFieldRow[]]
}>()

const previewPicker = inject(PREVIEW_PICKER_KEY, null)

const localFields = ref<CrawlFieldRow[]>([])
const probingIndex = ref(-1)
const pickingRowIndex = ref(-1)
const lastProbeSamples = ref<string[]>([])
const lastProbeCount = ref(0)

const pickerAvailable = computed(() => Boolean(previewPicker))
const pickingActive = computed(() => unref(previewPicker?.picking) ?? false)

function emitFields() {
  emit('update:fields', localFields.value)
}

function addRow() {
  localFields.value.push({ name: '', selector: '' })
  emitFields()
}

function removeRow(index: number) {
  if (pickingRowIndex.value === index) {
    previewPicker?.stopPick()
    pickingRowIndex.value = -1
  }
  localFields.value.splice(index, 1)
  emitFields()
}

function pickFromPage(index: number) {
  if (!previewPicker) {
    ElMessage.warning('请先在上方用「代理嵌入」加载预览')
    return
  }
  if (pickingActive.value && pickingRowIndex.value === index) {
    previewPicker.stopPick()
    pickingRowIndex.value = -1
    return
  }
  pickingRowIndex.value = index
  const started = previewPicker.startPick(({ selector, textSample }) => {
    pickingRowIndex.value = -1
    const row = localFields.value[index]
    if (!row) return
    const guessName =
      textSample && !row.name.trim()
        ? textSample.slice(0, 24).replace(/[^\w\u4e00-\u9fa5]+/g, '_')
        : ''
    const next = [...localFields.value]
    next[index] = {
      name: row.name.trim() || guessName || row.name,
      selector
    }
    localFields.value = next
    emitFields()
    if (textSample) {
      lastProbeSamples.value = [textSample]
      lastProbeCount.value = 1
    }
  })
  if (!started) {
    pickingRowIndex.value = -1
  }
}

function probeInPreviewIframe(selector: string): string[] | null {
  const doc = previewPicker?.getDocument?.() ?? null
  if (!doc) return null
  try {
    const nodes = doc.querySelectorAll(selector.trim())
    const samples: string[] = []
    nodes.forEach((node, i) => {
      if (i >= 8) return
      const text = (node.textContent ?? '').replace(/\s+/g, ' ').trim()
      if (text) {
        samples.push(text.length > 200 ? `${text.slice(0, 200)}…` : text)
      }
    })
    return samples
  } catch {
    return null
  }
}

async function probeField(index: number) {
  const row = localFields.value[index]
  const probeUrl = (props.previewUrl || props.targetUrl)?.trim()
  if (!row?.selector.trim() || !probeUrl) return
  probingIndex.value = index
  try {
    const localSamples = probeInPreviewIframe(row.selector)
    if (localSamples !== null) {
      lastProbeSamples.value = localSamples
      lastProbeCount.value = localSamples.length
      if (!localSamples.length) {
        ElMessage.warning('预览 DOM 中未匹配到元素，请重新点选')
      } else {
        ElMessage.success(`预览内匹配 ${localSamples.length} 条`)
      }
      return
    }

    const res = await probeSelector({
      targetUrl: probeUrl,
      selector: row.selector.trim(),
      crawlRules: props.crawlRulesPayload
    })
    lastProbeSamples.value = res.samples
    lastProbeCount.value = res.matchCount
    if (!res.matchCount) {
      ElMessage.warning('未匹配到元素，请调整选择器')
    }
  } catch (e: unknown) {
    ElMessage.error(e instanceof Error ? e.message : '试选失败')
  } finally {
    probingIndex.value = -1
  }
}

watch(
  () => props.fields,
  (val) => {
    if (pickingActive.value) return
    localFields.value = val?.length ? val.map((f) => ({ ...f })) : [{ name: '', selector: '' }]
  },
  { immediate: true, deep: true }
)

watch(pickingActive, (active) => {
  if (!active) {
    pickingRowIndex.value = -1
  }
})
</script>

<style scoped lang="scss">
.field-rows {
  width: 100%;
}

.field-row {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
  align-items: center;
  flex-wrap: wrap;
}

.field-name {
  width: 120px;
  flex-shrink: 0;
}

.field-selector {
  flex: 1;
  min-width: 160px;
}

.is-active {
  font-weight: 600;
  color: #409eff;
}

.probe-result {
  margin: 4px 0 12px;
  padding: 8px;
  background: #f0f9eb;
  border-radius: 4px;
  font-size: 12px;
}

.sample {
  word-break: break-all;
  line-height: 1.5;
  color: #606266;
}
</style>
