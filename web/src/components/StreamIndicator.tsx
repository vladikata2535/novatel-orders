import { Chip } from '@mui/material';
import type { StreamMode } from '../hooks/useEventStream';

const labels: Record<StreamMode, string> = {
  connecting: 'Connecting',
  live: 'Live',
  polling: 'Polling every 3 s',
};

export function StreamIndicator({ mode }: { mode: StreamMode }) {
  return (
    <Chip
      size="small"
      variant="outlined"
      color={mode === 'live' ? 'success' : 'default'}
      label={labels[mode]}
    />
  );
}
