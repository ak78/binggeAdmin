export const TASK_STATUS_MAP: Record<string, { label: string; type: '' | 'success' | 'warning' | 'info' | 'danger' }> = {
  PENDING: { label: '待开始', type: 'info' },
  RUNNING: { label: '进行中', type: 'warning' },
  PAUSED: { label: '已暂停', type: '' },
  FAILED: { label: '失败', type: 'danger' },
  COMPLETED: { label: '完成', type: 'success' }
}

export const RESULT_STATUS_MAP: Record<string, { label: string; type: '' | 'success' | 'warning' | 'info' | 'danger' }> = {
  QUEUED: { label: '排队中', type: 'info' },
  RUNNING: { label: '执行中', type: 'warning' },
  SUCCESS: { label: '成功', type: 'success' },
  FAILED: { label: '失败', type: 'danger' },
  CANCELLED: { label: '已取消', type: '' }
}

export const TASK_TYPE_OPTIONS = [
  { label: '列表页', value: 'LIST' },
  { label: '详情页', value: 'DETAIL' },
  { label: 'API', value: 'API' }
]
