import { ChangeEvent, FormEvent, useState } from 'react'
import { Box, Button, TextField, Typography } from '@mui/material'
import { startTraffic } from '../../../entities/statistics'
import type { TrafficFormState, TrafficSummary } from '../../../entities/statistics'

const defaultForm: TrafficFormState = {
  durationSeconds: 10,
  requestsPerSecond: 5,
  delayMillis: 1000,
}

export function TrafficGeneratorForm() {
  const [formState, setFormState] = useState<TrafficFormState>(defaultForm)
  const [message, setMessage] = useState('')
  const [loading, setLoading] = useState(false)

  const handleChange = (field: keyof TrafficFormState) => (event: ChangeEvent<HTMLInputElement>) => {
    setFormState((prev) => ({ ...prev, [field]: Number(event.target.value) }))
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setLoading(true)
    setMessage('Запускаем трафик...')
    try {
      const summary: TrafficSummary = await startTraffic(formState)
      setMessage(
        `Поток запущен: ${summary.scheduledRequests} заявок за ${summary.durationSeconds}с ` +
          `при ${summary.requestsPerSecond} req/s и задержке ${summary.delayMillis} мс.`,
      )
    } catch (error) {
      setMessage(error instanceof Error ? error.message : 'Ошибка запуска трафика')
    } finally {
      setLoading(false)
    }
  }

  return (
    <Box component="form" onSubmit={handleSubmit} sx={{ display: 'grid', gap: 2, mb: 1.5 }}>
      <TextField
        label="Длительность (сек.)"
        type="number"
        value={formState.durationSeconds}
        onChange={handleChange('durationSeconds')}
        inputProps={{ min: 1 }}
        required
      />
      <TextField
        label="Запросов в секунду"
        type="number"
        value={formState.requestsPerSecond}
        onChange={handleChange('requestsPerSecond')}
        inputProps={{ min: 1 }}
        required
      />
      <TextField
        label="Задержка статуса (мс)"
        type="number"
        value={formState.delayMillis}
        onChange={handleChange('delayMillis')}
        inputProps={{ min: 0 }}
        required
      />
      <Button type="submit" variant="contained" disabled={loading}>
        {loading ? 'Запускаем...' : 'Запустить поток заявок'}
      </Button>
      <Typography variant="body2" sx={{ color: '#1e293b' }}>
        {message}
      </Typography>
    </Box>
  )
}
