<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="名称">
          <el-input v-model="query.name" clearable placeholder="模糊搜索" @keyup.enter="loadData" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="query.targetUrl" clearable placeholder="模糊搜索" @keyup.enter="loadData" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.type" clearable placeholder="全部" style="width: 120px">
            <el-option v-for="o in TASK_TYPE_OPTIONS" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="任务状态">
          <el-select v-model="query.taskStatus" clearable placeholder="全部" style="width: 120px">
            <el-option v-for="(v, k) in TASK_STATUS_MAP" :key="k" :label="v.label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item label="最新结果">
          <el-select v-model="query.latestResultStatus" clearable placeholder="全部" style="width: 120px">
            <el-option v-for="(v, k) in RESULT_STATUS_MAP" :key="k" :label="v.label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <div class="toolbar">
        <el-button type="primary" @click="$router.push('/crawler/tasks/create')">新增任务</el-button>
        <el-button type="warning" :disabled="!hasStoppableSelection" @click="handleBatchStop">
          批量停止
        </el-button>
      </div>

      <el-table
        v-loading="loading"
        :data="tableData"
        border
        stripe
        @selection-change="onSelectionChange"
      >
        <el-table-column type="selection" width="48" />
        <el-table-column prop="name" label="任务名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="type" label="类型" width="90" />
        <el-table-column prop="targetUrl" label="目标地址" min-width="200" show-overflow-tooltip />
        <el-table-column label="任务状态" width="100">
          <template #default="{ row }">
            <el-tag :type="TASK_STATUS_MAP[row.taskStatus]?.type">
              {{ TASK_STATUS_MAP[row.taskStatus]?.label ?? row.taskStatus }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最新结果" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.latestResultStatus" :type="RESULT_STATUS_MAP[row.latestResultStatus]?.type">
              {{ RESULT_STATUS_MAP[row.latestResultStatus]?.label ?? row.latestResultStatus }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="进度" width="80">
          <template #default="{ row }">
            {{ row.latestProgressPct != null ? `${row.latestProgressPct}%` : '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="cronExpr" label="Cron" width="130" show-overflow-tooltip />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row.id)">详情</el-button>
            <el-button link type="success" :disabled="!canStartTask(row)" @click="handleStart(row)">
              执行
            </el-button>
            <el-button link type="warning" :disabled="!canStopTask(row)" @click="handleStop(row)">
              停止
            </el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        class="pagination"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @change="loadData"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  batchStopTasks,
  deleteTask,
  fetchTaskPage,
  startTask,
  stopTask
} from '@/api/modules/crawler/task'
import { RESULT_STATUS_MAP, TASK_STATUS_MAP, TASK_TYPE_OPTIONS } from '@/constants/crawlerStatus'
import type { CrawlerTaskVO, TaskQuery } from '@/types/modules/crawler'
import { canStartTask, canStopTask } from '@/utils/taskActions'

const router = useRouter()
const loading = ref(false)
const tableData = ref<CrawlerTaskVO[]>([])
const total = ref(0)
const selectedIds = ref<number[]>([])
const selectedRows = ref<CrawlerTaskVO[]>([])

const hasStoppableSelection = computed(() => selectedRows.value.some(canStopTask))

const query = reactive<TaskQuery>({
  page: 1,
  size: 20,
  name: '',
  targetUrl: '',
  type: '',
  taskStatus: '',
  latestResultStatus: ''
})

function onSelectionChange(rows: CrawlerTaskVO[]) {
  selectedRows.value = rows
  selectedIds.value = rows.map((r) => r.id)
}

async function loadData() {
  loading.value = true
  try {
    const res = await fetchTaskPage({ ...query })
    tableData.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.name = ''
  query.targetUrl = ''
  query.type = ''
  query.taskStatus = ''
  query.latestResultStatus = ''
  query.page = 1
  loadData()
}

function goDetail(id: number) {
  router.push({ name: 'CrawlerTaskDetail', params: { taskId: String(id) } })
}

async function handleStart(row: CrawlerTaskVO) {
  const { resultId } = await startTask(row.id)
  ElMessage.success(`已触发执行，结果 ID: ${resultId}`)
  loadData()
}

async function handleStop(row: CrawlerTaskVO) {
  await ElMessageBox.confirm(`确定停止任务「${row.name}」？`, '提示', { type: 'warning' })
  await stopTask(row.id)
  ElMessage.success('已停止')
  loadData()
}

async function handleBatchStop() {
  const stoppableIds = selectedRows.value.filter(canStopTask).map((r) => r.id)
  if (!stoppableIds.length) {
    ElMessage.warning('所选任务均不在执行中，无法停止')
    return
  }
  await ElMessageBox.confirm(`确定停止选中的 ${stoppableIds.length} 个执行中任务？`, '提示', {
    type: 'warning'
  })
  await batchStopTasks(stoppableIds)
  ElMessage.success('已批量停止')
  selectedRows.value = []
  selectedIds.value = []
  loadData()
}

async function handleDelete(row: CrawlerTaskVO) {
  await ElMessageBox.confirm(`确定删除任务「${row.name}」？`, '提示', { type: 'warning' })
  await deleteTask(row.id)
  ElMessage.success('已删除')
  loadData()
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.page-container {
  padding: 8px;
}

.filter-form {
  margin-bottom: 8px;
}

.toolbar {
  margin-bottom: 12px;
  display: flex;
  gap: 8px;
}

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
