<template>
  <div class="page-container">
    <el-card v-loading="loading" shadow="never" class="section">
      <template #header>
        <div class="card-header">
          <span>任务配置</span>
          <div class="header-actions">
            <el-button @click="$router.push('/crawler/tasks')">返回列表</el-button>
            <el-button type="success" :loading="starting" :disabled="!canStart" @click="handleStart">
              立即执行
            </el-button>
            <el-button type="warning" :loading="stopping" :disabled="!canStop" @click="handleStop">
              停止任务
            </el-button>
            <el-button :loading="validating" @click="handleValidate">预验证</el-button>
            <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
          </div>
        </div>
      </template>

      <ValidateResultPanel :result="validateResult" />

      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" class="task-form">
        <el-form-item label="任务名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="任务类型">
          <el-select
            v-model="form.type"
            filterable
            allow-create
            clearable
            default-first-option
            placeholder="选择已有类型或输入新类型"
            style="width: 100%; max-width: 360px"
          >
            <el-option v-for="t in taskTypes" :key="t" :label="t" :value="t" />
            <el-option v-for="o in TASK_TYPE_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="原始地址" prop="targetUrl">
          <el-input v-model="form.targetUrl" placeholder="https://example.com/list" />
        </el-form-item>
        <el-form-item label="请求头">
          <RequestHeadersEditor v-model="crawlRulesModel.requestHeaders" @update:model-value="syncCrawlRules" />
        </el-form-item>
        <el-form-item label="爬取规则" prop="crawlRules">
          <VisualCrawlRulesEditor
            v-model="form.crawlRules"
            :target-url="form.targetUrl"
            @update:model-value="onCrawlRulesChange"
          />
        </el-form-item>
        <el-form-item label="执行频率">
          <CronSchedulePicker v-model="form.cronExpr" />
        </el-form-item>
        <el-form-item label="任务状态">
          <el-tag :type="TASK_STATUS_MAP[taskStatus]?.type">
            {{ TASK_STATUS_MAP[taskStatus]?.label ?? taskStatus }}
          </el-tag>
        </el-form-item>

        <el-collapse v-model="riskCollapse" class="risk-collapse">
          <el-collapse-item name="risk">
            <template #title>
              <span class="collapse-title">高级选项：风控与 robots</span>
            </template>
            <el-alert type="info" :closable="false" show-icon class="risk-tip">
              <p><strong>风控检查</strong>：开启后会读取目标站点的 robots.txt，若禁止爬取则需关闭或勾选「强制绕过」。</p>
              <p><strong>强制绕过 robots</strong>：忽略 robots.txt 限制，仅建议在自有站点或已获授权时使用。</p>
            </el-alert>
            <el-form-item label="风控检查">
              <el-switch v-model="form.riskCheckEnabled" />
              <el-text type="info" size="small" class="switch-hint">默认开启</el-text>
            </el-form-item>
            <el-form-item label="强制绕过 robots">
              <el-switch v-model="form.forceBypassRobots" />
              <el-text type="info" size="small" class="switch-hint">默认关闭</el-text>
            </el-form-item>
          </el-collapse-item>
        </el-collapse>
      </el-form>
    </el-card>

    <el-card shadow="never" class="section">
      <template #header>
        <span>执行结果历史</span>
      </template>
      <el-table
        ref="resultTableRef"
        v-loading="resultLoading"
        :data="results"
        border
        :row-class-name="rowClassName"
      >
        <el-table-column prop="id" label="结果 ID" width="100" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="RESULT_STATUS_MAP[row.status]?.type">
              {{ RESULT_STATUS_MAP[row.status]?.label ?? row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="80">
          <template #default="{ row }">{{ row.progressPct }}%</template>
        </el-table-column>
        <el-table-column prop="startedAt" label="开始时间" min-width="170" />
        <el-table-column prop="finishedAt" label="结束时间" min-width="170" />
        <el-table-column label="耗时" width="100">
          <template #default="{ row }">
            {{ row.durationMs != null ? `${row.durationMs}ms` : '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="failReason" label="失败原因" min-width="160" show-overflow-tooltip />
        <el-table-column label="导出" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleExport(row.id, 'csv')">CSV</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="resultQuery.page"
        v-model:page-size="resultQuery.size"
        class="pagination"
        :total="resultTotal"
        layout="total, prev, pager, next"
        @change="loadResults"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import { exportResult, fetchTaskResults } from '@/api/modules/crawler/result'
import {
  fetchTaskDetail,
  fetchTaskTypes,
  startTask,
  stopTask,
  updateTask,
  validateTask,
  type ValidateResponse
} from '@/api/modules/crawler/task'
import CronSchedulePicker from '@/components/crawler/CronSchedulePicker.vue'
import RequestHeadersEditor from '@/components/crawler/RequestHeadersEditor.vue'
import ValidateResultPanel from '@/components/crawler/ValidateResultPanel.vue'
import VisualCrawlRulesEditor from '@/components/crawler/VisualCrawlRulesEditor.vue'
import { RESULT_STATUS_MAP, TASK_STATUS_MAP, TASK_TYPE_OPTIONS } from '@/constants/crawlerStatus'
import {
  defaultCrawlRules,
  fromApiCrawlRules,
  hasValidCrawlFields,
  toApiCrawlRules,
  type CrawlRulesModel
} from '@/types/crawlRules'
import { canStartTask, canStopTask } from '@/utils/taskActions'
import type { CrawlerJobResultVO, CrawlerTaskForm, CrawlerTaskVO } from '@/types/modules/crawler'

const route = useRoute()
const taskId = Number(route.params.taskId)
const highlightResultId = route.query.resultId ? Number(route.query.resultId) : null

const loading = ref(false)
const saving = ref(false)
const starting = ref(false)
const stopping = ref(false)
const validating = ref(false)
const validateResult = ref<ValidateResponse | null>(null)
const resultLoading = ref(false)
const taskStatus = ref('')
const latestResultStatus = ref<string | undefined>()
const taskTypes = ref<string[]>([])
const riskCollapse = ref<string[]>([])
const formRef = ref<FormInstance>()
const resultTableRef = ref()

const crawlRulesModel = ref<CrawlRulesModel>(defaultCrawlRules())

const form = reactive({
  name: '',
  type: '',
  targetUrl: '',
  crawlRules: toApiCrawlRules(defaultCrawlRules()) as Record<string, unknown>,
  cronExpr: '',
  riskCheckEnabled: true,
  forceBypassRobots: false
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  targetUrl: [{ required: true, message: '请输入目标地址', trigger: 'blur' }],
  crawlRules: [
    {
      validator: (_r, _v, cb) => {
        const model = fromApiCrawlRules(form.crawlRules)
        if (hasValidCrawlFields(model)) {
          cb()
        } else {
          cb(new Error('请至少配置一个有效的字段名与 CSS 选择器'))
        }
      },
      trigger: 'change'
    }
  ]
}

const results = ref<CrawlerJobResultVO[]>([])
const resultTotal = ref(0)
const resultQuery = reactive({ page: 1, size: 10 })

const taskRow = computed<CrawlerTaskVO>(() => ({
  id: taskId,
  name: form.name,
  targetUrl: form.targetUrl,
  taskStatus: taskStatus.value,
  latestResultStatus: latestResultStatus.value
}))

const canStop = computed(() => canStopTask(taskRow.value))
const canStart = computed(() => canStartTask(taskRow.value))

function syncCrawlRules() {
  form.crawlRules = toApiCrawlRules({
    ...crawlRulesModel.value,
    requestHeaders: crawlRulesModel.value.requestHeaders
  }) as Record<string, unknown>
}

function onCrawlRulesChange(rules: Record<string, unknown>) {
  form.crawlRules = rules
  crawlRulesModel.value = fromApiCrawlRules(rules)
}

function buildPayload(): CrawlerTaskForm {
  return {
    name: form.name,
    type: form.type || undefined,
    targetUrl: form.targetUrl,
    crawlRules: form.crawlRules,
    cronExpr: form.cronExpr || undefined,
    riskCheckEnabled: form.riskCheckEnabled,
    forceBypassRobots: form.forceBypassRobots
  }
}

/** 将旧版单字段 authToken 迁移到 requestHeaders */
function mergeLegacyAuthToken(
  rules: Record<string, unknown>,
  authToken?: string
): Record<string, unknown> {
  const headers = Array.isArray(rules.requestHeaders) ? [...rules.requestHeaders] : []
  const hasAuthHeader = headers.some(
    (h: { name?: string }) => String(h?.name ?? '').toLowerCase() === 'authorization'
  )
  if (authToken?.trim() && !hasAuthHeader) {
    headers.push({ name: 'Authorization', value: `Bearer ${authToken.trim()}` })
    return { ...rules, requestHeaders: headers }
  }
  return rules
}

function rowClassName({ row }: { row: CrawlerJobResultVO }) {
  return row.id === highlightResultId ? 'result-row--highlight' : ''
}

async function loadTask() {
  loading.value = true
  try {
    const detail = await fetchTaskDetail(taskId)
    taskStatus.value = detail.taskStatus
    form.name = detail.name
    form.type = detail.type ?? ''
    form.targetUrl = detail.targetUrl
    form.cronExpr = detail.cronExpr ?? ''
    form.riskCheckEnabled = detail.riskCheckEnabled
    form.forceBypassRobots = detail.forceBypassRobots
    const rules = mergeLegacyAuthToken(
      (detail.crawlRules ?? { selectors: { title: 'h1' } }) as Record<string, unknown>,
      detail.authToken
    )
    onCrawlRulesChange(rules)
  } finally {
    loading.value = false
  }
}

async function loadResults() {
  resultLoading.value = true
  try {
    const res = await fetchTaskResults(taskId, resultQuery)
    results.value = res.records
    resultTotal.value = res.total
    const active = res.records.find((r) => r.status === 'RUNNING' || r.status === 'QUEUED')
    latestResultStatus.value = active?.status ?? res.records[0]?.status
    if (highlightResultId) {
      await nextTick()
      const el = document.querySelector('.result-row--highlight')
      el?.scrollIntoView({ behavior: 'smooth', block: 'center' })
    }
  } finally {
    resultLoading.value = false
  }
}

async function handleValidate() {
  await formRef.value?.validate()
  validating.value = true
  try {
    validateResult.value = await validateTask(buildPayload())
    ElMessage[validateResult.value.passed ? 'success' : 'warning'](
      validateResult.value.passed ? '预验证通过' : '预验证存在问题，请查看上方明细'
    )
  } finally {
    validating.value = false
  }
}

async function handleExport(resultId: number, format: 'csv' | 'xlsx') {
  const res = await exportResult(resultId, format)
  const blob = res.data as Blob
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `crawler-result-${resultId}.${format === 'xlsx' ? 'xlsx' : 'csv'}`
  a.click()
  URL.revokeObjectURL(url)
}

async function handleStart() {
  starting.value = true
  try {
    const { resultId } = await startTask(taskId)
    ElMessage.success(`已触发执行，结果 ID: ${resultId}`)
    await loadResults()
    await loadTask()
  } finally {
    starting.value = false
  }
}

async function handleStop() {
  await ElMessageBox.confirm('确定停止该任务？', '提示', { type: 'warning' })
  stopping.value = true
  try {
    await stopTask(taskId)
    ElMessage.success('已停止')
    await loadTask()
    await loadResults()
  } finally {
    stopping.value = false
  }
}

async function handleSave() {
  await formRef.value?.validate()
  saving.value = true
  try {
    await updateTask(taskId, buildPayload())
    ElMessage.success('已保存')
    await loadTask()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  try {
    taskTypes.value = await fetchTaskTypes()
  } catch {
    taskTypes.value = []
  }
  loadTask()
  loadResults()
})
</script>

<style scoped lang="scss">
.page-container {
  padding: 8px;
}

.section {
  margin-bottom: 16px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  flex-wrap: wrap;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  justify-content: flex-end;
}

.task-form {
  max-width: 100%;
}

.risk-collapse {
  margin-bottom: 8px;
  max-width: 900px;
}

.collapse-title {
  font-weight: 500;
}

.risk-tip {
  margin-bottom: 16px;

  p {
    margin: 4px 0;
    font-size: 13px;
    line-height: 1.6;
  }
}

.switch-hint {
  margin-left: 8px;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}

:deep(.result-row--highlight) {
  background-color: #fdf6ec !important;

  td {
    border-left: 3px solid #e6a23c;
  }
}
</style>
