import { useState } from 'react'
import { Button } from '@mui/material'
import { resetStatistics } from '../../../entities/statistics'

type ResetStatisticsButtonProps = {
  onReset?: () => void
}

export function ResetStatisticsButton({ onReset }: ResetStatisticsButtonProps) {
  const [loading, setLoading] = useState(false)

  const handleReset = async () => {
    setLoading(true)
    try {
      await resetStatistics()
      onReset?.()
    } catch (error) {
      alert(error instanceof Error ? error.message : 'Ошибка сброса')
    } finally {
      setLoading(false)
    }
  }

  return (
    <Button
      variant="contained"
      color="error"
      onClick={handleReset}
      disabled={loading}
      fullWidth
      sx={{
        py: 1.2,
        fontWeight: 700,
        borderRadius: 2,
        boxShadow: '0 10px 20px rgba(220, 38, 38, 0.3)',
        background: 'linear-gradient(120deg, #ef4444, #dc2626)',
        '&:hover': { background: 'linear-gradient(120deg, #f75555, #e53b3b)' },
      }}
    >
      {loading ? 'Сбрасываем...' : 'Сбросить статистику'}
    </Button>
  )
}
