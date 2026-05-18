<template>
  <div class="cron-picker">
    <el-radio-group v-model="state.scheduleType" @change="emitCron">
      <el-radio label="manual">仅手动执行</el-radio>
      <el-radio label="scheduled">定时执行</el-radio>
    </el-radio-group>

    <template v-if="state.scheduleType === 'scheduled'">
      <div class="scheduled-panel">
        <el-form-item label="频率" label-width="72px" class="inner-item">
          <el-select v-model="state.preset" style="width: 200px" @change="onPresetChange">
            <el-option label="每小时" value="hourly" />
            <el-option label="每天" value="daily" />
            <el-option label="每周" value="weekly" />
            <el-option label="自定义 Cron" value="custom" />
          </el-select>
        </el-form-item>

        <el-form-item v-if="state.preset === 'hourly'" label="分钟" label-width="72px" class="inner-item">
          <el-input-number v-model="state.minute" :min="0" :max="59" @change="emitCron" />
          <span class="suffix">分（每小时触发一次）</span>
        </el-form-item>

        <template v-if="state.preset === 'daily'">
          <el-form-item label="时间" label-width="72px" class="inner-item">
            <el-time-picker
              v-model="timeValue"
              format="HH:mm"
              value-format="HH:mm"
              placeholder="选择时间"
              @change="onTimeChange"
            />
          </el-form-item>
        </template>

        <template v-if="state.preset === 'weekly'">
          <el-form-item label="星期" label-width="72px" class="inner-item">
            <el-select v-model="state.weekDay" style="width: 120px" @change="emitCron">
              <el-option v-for="w in WEEKDAY_OPTIONS" :key="w.value" :label="w.label" :value="w.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="时间" label-width="72px" class="inner-item">
            <el-time-picker
              v-model="timeValue"
              format="HH:mm"
              value-format="HH:mm"
              placeholder="选择时间"
              @change="onTimeChange"
            />
          </el-form-item>
        </template>

        <el-form-item v-if="state.preset === 'custom'" label="Cron" label-width="72px" class="inner-item">
          <el-input
            v-model="state.customCron"
            placeholder="6 位表达式，如 0 0 8 * * ?"
            @change="emitCron"
          />
        </el-form-item>

        <el-text type="info" size="small" class="preview">
          预览：{{ cronPreview }}
        </el-text>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import {
  WEEKDAY_OPTIONS,
  buildCronExpr,
  defaultCronForm,
  describeCron,
  parseCronExpr,
  type CronFormState
} from '@/utils/cron'

const props = defineProps<{
  modelValue: string
}>()

const emit = defineEmits<{
  'update:modelValue': [value: string]
}>()

const state = ref<CronFormState>(defaultCronForm())
const timeValue = ref('08:00')

const cronPreview = computed(() => describeCron(buildCronExpr(state.value)))

function syncTimeFromState() {
  timeValue.value = `${String(state.value.hour).padStart(2, '0')}:${String(state.value.minute).padStart(2, '0')}`
}

function onTimeChange(val: string | null) {
  if (!val) return
  const [h, m] = val.split(':').map(Number)
  state.value.hour = h
  state.value.minute = m
  emitCron()
}

function onPresetChange() {
  emitCron()
}

function emitCron() {
  const expr = buildCronExpr(state.value)
  emit('update:modelValue', expr)
}

watch(
  () => props.modelValue,
  (expr) => {
    state.value = parseCronExpr(expr || '')
    syncTimeFromState()
  },
  { immediate: true }
)

watch(
  () => state.value.minute,
  () => {
    if (state.value.scheduleType === 'scheduled') {
      syncTimeFromState()
      emitCron()
    }
  }
)

watch(
  state,
  () => {
    if (state.value.scheduleType === 'scheduled') {
      emitCron()
    }
  },
  { deep: true }
)
</script>

<style scoped lang="scss">
.cron-picker {
  width: 100%;
}

.scheduled-panel {
  margin-top: 12px;
  padding: 12px;
  background: #fafafa;
  border-radius: 4px;
  border: 1px solid #ebeef5;
}

.inner-item {
  margin-bottom: 12px;
}

.suffix {
  margin-left: 8px;
  color: #909399;
  font-size: 13px;
}

.preview {
  display: block;
  margin-top: 4px;
}
</style>
