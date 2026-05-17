<template>
  <div class="page-container">
    <el-card v-loading="loading" shadow="never" class="section">
      <template #header>
        <div class="card-header">
          <span>任务配置</span>
          <div>
            <el-button @click="$router.push('/crawler/tasks')">返回列表</el-button>
            <el-button type="success" :loading="starting" @click="handleStart">立即执行</el-button>
            <el-button type="warning" :loading="stopping" @click="handleStop">停止任务</el-button>
            <el-button :loading="validating" @click="handleValidate">预验证</el-button>
            <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
          </div>
        </div>
      </template>

      <el-form v-if="form" ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="任务名称" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="任务类型">
          <el-select v-model="form.type" clearable style="width: 200px">
            <el-option v-for="o in TASK_TYPE_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="原始地址" prop="targetUrl">
          <el-input v-model="form.targetUrl" />
        </el-form-item>
        <el-form-item label="鉴权 Token">
          <el-input v-model="form.authToken" type="password" show-password />
        </el-form-item>
        <el-form-item label="爬取规则" prop="crawlRulesText">
          <el-input v-model="form.crawlRulesText" type="textarea" :rows="8" />
        </el-form-item>
        <el-form-item label="执行频率">
          <el-input v-model="form.cronExpr" />
        </el-form-item>
        <el-form-item label="任务状态">
          <el-tag :type="TASK_STATUS_MAP[taskStatus]?.type">
            {{ TASK_STATUS_MAP[taskStatus]?.label ?? taskStatus }}
          </el-tag>
        </el-form-item>
        <el-form-item label="风控检查">
          <el-switch v-model="form.riskCheckEnabled" />
        </el-form-item>
        <el-form-item label="强制绕过 robots">
          <el-switch v-model="form.forceBypassRobots" />
        </el-form-item>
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
import { nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import { exportResult } from '@/api/modules/crawler/result'
import { fetchTaskDetail, startTask, stopTask, updateTask, validateTask } from '@/api/modules/crawler/task'
import type { ValidateResponse } from '@/api/modules/crawler/task'
import { fetchTaskResults } from '@/api/modules/crawler/result'
import { RESULT_STATUS_MAP, TASK_STATUS_MAP, TASK_TYPE_OPTIONS } from '@/constants/crawlerStatus'
import type { CrawlerJobResultVO } from '@/types/modules/crawler'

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
const formRef = ref<FormInstance>()
const resultTableRef = ref()

const form = reactive({
  name: '',
  type: '',
  targetUrl: '',
  authToken: '',
  crawlRulesText: '{}',
  cronExpr: '',
  riskCheckEnabled: true,
  forceBypassRobots: false
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  targetUrl: [{ required: true, message: '请输入目标地址', trigger: 'blur' }],
  crawlRulesText: [
    {
      validator: (_r, v, cb) => {
        try {
          JSON.parse(v || '{}')
          cb()
        } catch {
          cb(new Error('爬取规则必须是合法 JSON'))
        }
      },
      trigger: 'blur'
    }
  ]
}

const results = ref<CrawlerJobResultVO[]>([])
const resultTotal = ref(0)
const resultQuery = reactive({ page: 1, size: 10 })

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
    form.authToken = detail.authToken ?? ''
    form.crawlRulesText = JSON.stringify(detail.crawlRules ?? {}, null, 2)
    form.cronExpr = detail.cronExpr ?? ''
    form.riskCheckEnabled = detail.riskCheckEnabled
    form.forceBypassRobots = detail.forceBypassRobots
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
    validateResult.value = await validateTask({
      name: form.name,
      type: form.type || undefined,
      targetUrl: form.targetUrl,
      authToken: form.authToken || undefined,
      crawlRules: JSON.parse(form.crawlRulesText),
      cronExpr: form.cronExpr || undefined,
      riskCheckEnabled: form.riskCheckEnabled,
      forceBypassRobots: form.forceBypassRobots
    })
    ElMessage[validateResult.value.passed ? 'success' : 'warning'](
      validateResult.value.passed ? '预验证通过' : '预验证存在问题'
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
    await updateTask(taskId, {
      name: form.name,
      type: form.type || undefined,
      targetUrl: form.targetUrl,
      authToken: form.authToken || undefined,
      crawlRules: JSON.parse(form.crawlRulesText),
      cronExpr: form.cronExpr || undefined,
      riskCheckEnabled: form.riskCheckEnabled,
      forceBypassRobots: form.forceBypassRobots
    })
    ElMessage.success('已保存')
    await loadTask()
  } finally {
    saving.value = false
  }
}

onMounted(() => {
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
  align-items: center;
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
