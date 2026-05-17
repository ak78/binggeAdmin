<template>
  <div class="page-container">
    <el-card shadow="never">
      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="任务 ID">
          <el-input-number v-model="query.taskId" :min="1" controls-position="right" clearable />
        </el-form-item>
        <el-form-item label="结果状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 120px">
            <el-option v-for="(v, k) in RESULT_STATUS_MAP" :key="k" :label="v.label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="tableData" border stripe @row-click="onRowClick">
        <el-table-column prop="id" label="结果 ID" width="90" />
        <el-table-column prop="taskName" label="任务名称" min-width="140" show-overflow-tooltip />
        <el-table-column prop="taskId" label="任务 ID" width="90" />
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
        <el-table-column label="预览" min-width="120">
          <template #default="{ row }">
            <span class="preview-text">{{ formatPreview(row.resultPreview) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click.stop="handleExport(row, 'csv')">CSV</el-button>
            <el-button link type="success" @click.stop="handleExport(row, 'xlsx')">Excel</el-button>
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
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { exportResult, fetchResultPage } from '@/api/modules/crawler/result'
import { RESULT_STATUS_MAP } from '@/constants/crawlerStatus'
import type { CrawlerJobResultVO, ResultQuery } from '@/types/modules/crawler'

const router = useRouter()
const loading = ref(false)
const tableData = ref<CrawlerJobResultVO[]>([])
const total = ref(0)

const query = reactive<ResultQuery>({
  page: 1,
  size: 20,
  taskId: undefined,
  status: ''
})

function formatPreview(preview?: Record<string, unknown>) {
  if (!preview) return '-'
  const text = JSON.stringify(preview)
  return text.length > 60 ? `${text.slice(0, 60)}...` : text
}

async function loadData() {
  loading.value = true
  try {
    const params = { ...query }
    if (!params.taskId) delete params.taskId
    if (!params.status) delete params.status
    const res = await fetchResultPage(params)
    tableData.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.taskId = undefined
  query.status = ''
  query.page = 1
  loadData()
}

async function handleExport(row: CrawlerJobResultVO, format: 'csv' | 'xlsx') {
  try {
    const res = await exportResult(row.id, format)
    const blob = res.data as Blob
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `crawler-result-${row.id}.${format === 'xlsx' ? 'xlsx' : 'csv'}`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('导出成功')
  } catch {
    ElMessage.error('导出失败')
  }
}

function onRowClick(row: CrawlerJobResultVO) {
  router.push({
    name: 'CrawlerTaskDetail',
    params: { taskId: String(row.taskId) },
    query: { resultId: String(row.id) }
  })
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

.pagination {
  margin-top: 16px;
  justify-content: flex-end;
}

.preview-text {
  font-size: 12px;
  color: #909399;
}

:deep(.el-table__row) {
  cursor: pointer;
}
</style>
