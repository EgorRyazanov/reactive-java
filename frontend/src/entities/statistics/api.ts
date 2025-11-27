import { apiClient } from '../../shared/api/client'
import type { StatsResponse, TrafficFormState, TrafficSummary } from './types'

export const fetchStatistics = () => apiClient.getJson<StatsResponse>('/api/statistics')

export const resetStatistics = () => apiClient.postJson<void>('/api/statistics/reset')

export const startTraffic = (payload: TrafficFormState) =>
  apiClient.postJson<TrafficSummary>('/api/data/traffic', payload)

export const openStatisticsStream = () => apiClient.createEventStream('/api/statistics/stream')
