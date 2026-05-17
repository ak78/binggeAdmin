import request, { type ApiResult } from '@/utils/request'

export interface HealthData {
  status: string
  application: string
  timestamp: string
}

export function fetchPlatformHealth() {
  return request.get<ApiResult<HealthData>>('/platform/health')
}

export function fetchCrawlerModuleHealth() {
  return request.get<ApiResult<{ module: string; status: string }>>('/modules/crawler/health')
}
