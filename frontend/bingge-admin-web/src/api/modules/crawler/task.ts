import request, { type ApiResult } from '@/utils/request'
import type {
  CrawlerTaskDetail,
  CrawlerTaskForm,
  CrawlerTaskVO,
  PageResult,
  TaskQuery
} from '@/types/modules/crawler'

function unwrap<T>(promise: Promise<{ data: ApiResult<T> }>) {
  return promise.then((res) => res.data.data as T)
}

export function fetchTaskPage(params: TaskQuery) {
  return unwrap<PageResult<CrawlerTaskVO>>(
    request.get('/modules/crawler/tasks', { params })
  )
}

export function fetchTaskDetail(id: number) {
  return unwrap<CrawlerTaskDetail>(request.get(`/modules/crawler/tasks/${id}`))
}

export function createTask(data: CrawlerTaskForm) {
  return unwrap<{ id: number }>(request.post('/modules/crawler/tasks', data))
}

export function updateTask(id: number, data: CrawlerTaskForm) {
  return unwrap<void>(request.put(`/modules/crawler/tasks/${id}`, data))
}

export function deleteTask(id: number) {
  return unwrap<void>(request.delete(`/modules/crawler/tasks/${id}`))
}

export function stopTask(id: number) {
  return unwrap<void>(request.post(`/modules/crawler/tasks/${id}/stop`))
}

export function batchStopTasks(taskIds: number[]) {
  return unwrap<void>(request.post('/modules/crawler/tasks/batch-stop', { taskIds }))
}

export function startTask(id: number) {
  return unwrap<{ resultId: number }>(request.post(`/modules/crawler/tasks/${id}/start`))
}

export interface ValidateResponse {
  passed: boolean
  warnings: string[]
  errors: string[]
}

export function validateTask(data: CrawlerTaskForm) {
  return unwrap<ValidateResponse>(request.post('/modules/crawler/tasks/validate', data))
}
