import { Paper, Stack, Typography } from '@mui/material'
import { ResetStatisticsButton } from '../../../features/reset-statistics'
import { TrafficGeneratorForm } from '../../../features/traffic-generator'

type ControlPanelProps = {
  onReset?: () => void
}

export function ControlPanel({ onReset }: ControlPanelProps) {
  return (
    <Stack spacing={2} sx={{ height: '100%' }}>
      <ResetStatisticsButton onReset={onReset} />

      <Paper sx={{ p: 3, borderRadius: 2, boxShadow: '0 12px 24px rgba(15, 23, 42, 0.08)' }}>
        <Typography variant="h6" gutterBottom>
          Поток заявок
        </Typography>
        <TrafficGeneratorForm />
      </Paper>
    </Stack>
  )
}
