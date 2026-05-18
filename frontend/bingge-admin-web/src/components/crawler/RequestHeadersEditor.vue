<template>
  <div class="headers-editor">
    <el-alert type="info" :closable="false" show-icon class="hint">
      配置访问目标 URL 时附带的 HTTP 请求头。常见示例：
      <code>Authorization: Bearer &lt;token&gt;</code>、
      <code>X-Api-Key</code>、<code>Cookie</code>。
      留空表示不附加额外请求头。
    </el-alert>

    <div v-for="(row, index) in rows" :key="index" class="header-row">
      <el-select
        v-model="row.name"
        filterable
        allow-create
        default-first-option
        placeholder="Header 名称"
        class="header-name"
        @change="emitChange"
      >
        <el-option v-for="p in presets" :key="p" :label="p" :value="p" />
      </el-select>
      <el-input
        v-model="row.value"
        placeholder="Header 值"
        class="header-value"
        @change="emitChange"
      />
      <el-button type="danger" link @click="removeRow(index)">删除</el-button>
    </div>

    <el-button type="primary" link @click="addRow">+ 添加请求头</el-button>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import type { RequestHeaderRow } from '@/types/crawlRules'

const props = defineProps<{
  modelValue: RequestHeaderRow[]
}>()

const emit = defineEmits<{
  'update:modelValue': [value: RequestHeaderRow[]]
}>()

const presets = ['Authorization', 'Cookie', 'X-Api-Key', 'X-Auth-Token', 'Referer', 'Accept']

const rows = ref<RequestHeaderRow[]>([])

function emitChange() {
  emit('update:modelValue', rows.value.filter((r) => r.name.trim() || r.value.trim()))
}

function addRow() {
  rows.value.push({ name: '', value: '' })
}

function removeRow(index: number) {
  rows.value.splice(index, 1)
  emitChange()
}

watch(
  () => props.modelValue,
  (val) => {
    rows.value = val?.length ? val.map((r) => ({ ...r })) : []
  },
  { immediate: true, deep: true }
)

watch(rows, emitChange, { deep: true })
</script>

<style scoped lang="scss">
.headers-editor {
  width: 100%;
}

.hint {
  margin-bottom: 12px;

  code {
    background: #f0f2f5;
    padding: 0 4px;
    border-radius: 2px;
    font-size: 12px;
  }
}

.header-row {
  display: flex;
  gap: 8px;
  margin-bottom: 8px;
  align-items: center;
}

.header-name {
  width: 180px;
  flex-shrink: 0;
}

.header-value {
  flex: 1;
}
</style>
