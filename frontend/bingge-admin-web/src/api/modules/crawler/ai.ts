import request, { type ApiResult } from '@/utils/request'

export interface AiChatMessage {
  role: 'user' | 'assistant' | 'system'
  content: string
}

export interface AiParseResponse {
  fields: Record<string, unknown>
  confidence?: Record<string, number>
  missingFields?: string[]
  hints?: string[]
}

function unwrap<T>(promise: Promise<{ data: ApiResult<T> }>) {
  return promise.then((res) => res.data.data as T)
}

export function parseTaskForm(data: {
  messages: AiChatMessage[]
  currentDraft?: Record<string, unknown>
}) {
  return unwrap<AiParseResponse>(request.post('/modules/crawler/ai/parse', data))
}
