import request, { type ApiResult } from '@/utils/request'
import type { CrawlerJobResultVO, PageResult, ResultQuery } from '@/types/modules/crawler'

function unwrap<T>(promise: Promise<{ data: ApiResult<T> }>) {
  return promise.then((res) => res.data.data as T)
}

export function fetchResultPage(params: ResultQuery) {
  return unwrap<PageResult<CrawlerJobResultVO>>(
    request.get('/modules/crawler/results', { params })
  )
}

export function fetchResultDetail(id: number) {
  return unwrap<CrawlerJobResultVO>(request.get(`/modules/crawler/results/${id}`))
}

export function fetchTaskResults(taskId: number, params: { page?: number; size?: number }) {
  return unwrap<PageResult<CrawlerJobResultVO>>(
    request.get(`/modules/crawler/tasks/${taskId}/results`, { params })
  )
}

export function exportResult(id: number, format: 'csv' | 'xlsx' = 'csv') {
  return request.get(`/modules/crawler/results/${id}/export`, {
    params: { format },
    responseType: 'blob'
  })
}
