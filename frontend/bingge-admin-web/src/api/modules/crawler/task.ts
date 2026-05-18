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

export interface ValidateDetail {
  robots?: { blocked: boolean; message?: string }
  reachability?: { reachable: boolean; message?: string }
  probe?: {
    success: boolean
    message?: string
    httpStatus?: number
    contentType?: string
    title?: string
    extractedFields?: Record<string, string[]>
    bodySnippet?: string
    pipelineStepCount?: number
  }
}

export interface ValidateResponse {
  passed: boolean
  warnings: string[]
  errors: string[]
  detail?: ValidateDetail
}

export function validateTask(data: CrawlerTaskForm) {
  return unwrap<ValidateResponse>(request.post('/modules/crawler/tasks/validate', data))
}

export function fetchTaskTypes() {
  return unwrap<string[]>(request.get('/modules/crawler/tasks/types'))
}

export interface PreviewResponse {
  httpStatus: number
  contentType: string
  title?: string
  bodyPreview?: string
  truncated?: boolean
  jsonPreview?: unknown
  contentLength: number
}

export function previewTarget(data: {
  targetUrl: string
  crawlRules?: Record<string, unknown>
  stepUrl?: string
}) {
  return unwrap<PreviewResponse>(request.post('/modules/crawler/tasks/preview', data))
}

export function createEmbedSession(data: {
  targetUrl: string
  crawlRules?: Record<string, unknown>
  stepUrl?: string
}) {
  return unwrap<{ embedId: string }>(request.post('/modules/crawler/tasks/embed-session', data))
}

export function probeSelector(data: {
  targetUrl: string
  selector: string
  crawlRules?: Record<string, unknown>
}) {
  return unwrap<{ matchCount: number; samples: string[] }>(
    request.post('/modules/crawler/tasks/probe-selector', data)
  )
}
